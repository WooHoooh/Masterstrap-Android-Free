package com.masterstrap.rbx;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.os.ParcelFileDescriptor;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import rikka.shizuku.ShizukuRemoteProcess;

/**
 * Regression tests for the Shizuku command runner.
 *
 * <p>The Shizuku server throws {@code IllegalThreadStateException("process hasn't exited")}
 * from {@code exitValue()} while a command is running. Across the binder it reaches the app as
 * a plain {@code RuntimeException}, so the JDK default {@code Process.waitFor(timeout)} failed
 * every Shizuku command at once with "Command failed: process hasn't exited".
 * {@link ShellExecutor#waitForExit} must use Shizuku's own {@code waitForTimeout} instead.</p>
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ShellExecutorTest {

    @Test
    public void localProcessReturnsOutputAndExitCode() throws Exception {
        Process process = new ProcessBuilder("sh", "-c", "echo hello; exit 3")
                .redirectErrorStream(true).start();
        ShellExecutor.Result result = ShellExecutor.runProcess(process, null, 5000);

        assertFalse(result.ok);
        assertEquals(3, result.exitCode);
        assertEquals("hello", result.output);
    }

    @Test
    public void localProcessReadsStdinAndSucceeds() throws Exception {
        Process process = new ProcessBuilder("sh", "-c", "cat")
                .redirectErrorStream(true).start();
        ShellExecutor.Result result = ShellExecutor.runProcess(process, "{\"A\":1}", 5000);

        assertTrue(result.ok);
        assertEquals(0, result.exitCode);
        assertEquals("{\"A\":1}", result.output);
    }

    @Test
    public void localProcessTimeoutIsReported() throws Exception {
        Process process = new ProcessBuilder("sh", "-c", "exec sleep 5")
                .redirectErrorStream(true).start();
        long start = System.nanoTime();
        ShellExecutor.Result result = ShellExecutor.runProcess(process, null, 300);
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

        assertFalse(result.ok);
        assertTrue("Expected a timeout message, got: " + result.output,
                result.output.contains("Timed out after 300 ms"));
        assertTrue("Timeout took too long: " + elapsedMs + " ms", elapsedMs < 4000);
        long deadline = System.currentTimeMillis() + 2000;
        while (process.isAlive() && System.currentTimeMillis() < deadline) {
            Thread.sleep(25);
        }
        assertFalse("Timed-out process must be destroyed", process.isAlive());
    }

    @Test
    public void parseResultExtractsMarkerAndCode() {
        ShellExecutor.Result ok = ShellExecutor.parseResult("some output\n__MS_RC_0__\n", -1, true);
        assertTrue(ok.ok);
        assertEquals(0, ok.exitCode);
        assertEquals("some output", ok.output);

        ShellExecutor.Result failed = ShellExecutor.parseResult("problem\n__MS_RC_7__", 0, true);
        assertFalse(failed.ok);
        assertEquals(7, failed.exitCode);
        assertEquals("problem", failed.output);

        ShellExecutor.Result unfinished = ShellExecutor.parseResult("partial", 0, false);
        assertFalse(unfinished.ok);
    }

    @Test
    public void parseResultFailureWithoutMarkerUsesExitCode() {
        ShellExecutor.Result failed = ShellExecutor.parseResult("", 2, true);
        assertFalse(failed.ok);
        assertEquals(2, failed.exitCode);
    }

    @Test
    public void shizukuProcessUsesRemoteWaitForTimeout() throws Exception {
        FakeRemote fake = new FakeRemote();
        ShizukuRemoteProcess process = newShizukuProcess(fake.proxy());

        assertTrue(ShellExecutor.waitForExit(process, 1500));
        assertEquals("Shizuku must be waited on with waitForTimeout", 1,
                fake.waitForTimeoutCalls.get());
        assertEquals(7, process.exitValue());
    }

    @Test
    public void writeCommandsWorkInARealShell() throws Exception {
        String quotedTmp = ShellExecutor.shellQuote("/data/local/tmp/ClientAppSettings.json.msnew");
        String content = "{\n"
                + "  \"FFlagDebugSkyGray\": \"True\",\n"
                + "  \"DFIntTaskSchedulerTargetFps\": 60,\n"
                + "  \"quote\": \"it's ok $HOME `x` \\ and \"quoted\"\"\n"
                + "}\n";
        List<String> commands = ShellExecutor.buildWriteCommands(quotedTmp, content);
        assertEquals(1, commands.size());
        assertTrue(commands.get(0).startsWith("printf '%s' '"));
        assertTrue(commands.get(0).endsWith(" > '/data/local/tmp/ClientAppSettings.json.msnew'"));

        // Replace the device path with a temp path and run the command in a real shell.
        File out = File.createTempFile("ms-flags", ".json");
        File tmp = new File(out.getParentFile(), out.getName() + ".msnew");
        String localCommands = commands.get(0).replace("/data/local/tmp/ClientAppSettings.json.msnew",
                tmp.getAbsolutePath().replace("'", "'\\''"));
        Process process = new ProcessBuilder("sh", "-c", localCommands)
                .redirectErrorStream(true).start();
        ShellExecutor.Result result = ShellExecutor.runProcess(process, null, 5000);
        assertTrue("printf write failed: " + result.output, result.ok);
        assertEquals(content, new String(Files.readAllBytes(tmp.toPath()), StandardCharsets.UTF_8));
        //noinspection ResultOfMethodCallIgnored
        tmp.delete();
        //noinspection ResultOfMethodCallIgnored
        out.delete();
    }

    @Test
    public void largeContentIsSplitIntoAppendCommandsWithoutLosingCharacters() throws Exception {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 4000; i++) {
            builder.append("\"flag_").append(i).append("\": \"value_").append(i).append("\",\n");
        }
        String content = builder.toString();
        File dir = Files.createTempDirectory("ms-write-test").toFile();
        File target = new File(dir, "settings.json.msnew");
        List<String> commands = ShellExecutor.buildWriteCommands(
                ShellExecutor.shellQuote(target.getAbsolutePath()), content);
        assertTrue("Expected several chunks, got " + commands.size(), commands.size() > 1);
        assertTrue(commands.get(0).contains(" > '"));
        for (int i = 1; i < commands.size(); i++) {
            assertTrue(commands.get(i).contains(" >> '"));
            assertTrue("Chunk too large for a binder call", commands.get(i).length() < 100 * 1024);
        }
        for (String command : commands) {
            Process process = new ProcessBuilder("sh", "-c", command)
                    .redirectErrorStream(true).start();
            ShellExecutor.Result result = ShellExecutor.runProcess(process, null, 5000);
            assertTrue("chunk failed: " + result.output, result.ok);
        }
        assertEquals(content, new String(Files.readAllBytes(target.toPath()), StandardCharsets.UTF_8));
        //noinspection ResultOfMethodCallIgnored
        target.delete();
        //noinspection ResultOfMethodCallIgnored
        dir.delete();
    }

    @Test
    public void emptyContentStillBuildsOneTruncatingCommand() {
        List<String> commands = ShellExecutor.buildWriteCommands(ShellExecutor.shellQuote("/x"), "");
        assertEquals(1, commands.size());
        assertEquals("printf '%s' '' > '/x'", commands.get(0));
    }

    @Test
    public void fullWriteSequenceWorksInARealShell() throws Exception {
        File dir = Files.createTempDirectory("ms-seq-test").toFile();
        File target = new File(dir, "settings.json");
        String tmpPath = target.getAbsolutePath() + ".msnew";
        String quotedTmp = ShellExecutor.shellQuote(tmpPath);
        String quotedTarget = ShellExecutor.shellQuote(target.getAbsolutePath());
        String content = "{\n"
                + "  \"DFIntDebugDynamicRenderKiloPixels\": 230,\n"
                + "  \"FFlagDebugSkyGray\": \"True\",\n"
                + "  \"note\": \"it's $HOME `x`\"\n"
                + "}\n";
        List<String> commands = new ArrayList<>(ShellExecutor.buildWriteCommands(quotedTmp, content));
        commands.add(ShellExecutor.buildFinishCommand(quotedTmp, quotedTarget, "0644"));
        for (String command : commands) {
            Process process = new ProcessBuilder("sh", "-c", command)
                    .redirectErrorStream(true).start();
            ShellExecutor.Result result = ShellExecutor.runProcess(process, null, 5000);
            assertTrue("command failed: " + command + " -> " + result.output, result.ok);
        }
        assertEquals(content, new String(Files.readAllBytes(target.toPath()), StandardCharsets.UTF_8));
        assertEquals("rw-r--r--",
                PosixFilePermissions.toString(Files.getPosixFilePermissions(target.toPath())));
        assertFalse("temp file must be moved away", new File(tmpPath).exists());
        //noinspection ResultOfMethodCallIgnored
        target.delete();
        //noinspection ResultOfMethodCallIgnored
        dir.delete();
    }

    @Test
    public void runProcessWithFakeShizukuProcessReadsOutputAndExitCode() throws Exception {
        FakeRemote fake = new FakeRemote();
        fake.exitCode = 0;
        fake.stdout = pipeWith("flags injected\n__MS_RC_0__\n");
        ShizukuRemoteProcess process = newShizukuProcess(fake.proxy());

        ShellExecutor.Result result = ShellExecutor.runProcess(process, null, 2000);

        assertTrue("Expected success, got: " + result.output, result.ok);
        assertEquals(0, result.exitCode);
        assertEquals("flags injected", result.output);
        assertEquals(1, fake.waitForTimeoutCalls.get());
        assertFalse(fake.destroyed);
    }

    @Test
    public void runProcessWithFakeShizukuProcessReportsNonZeroExitCode() throws Exception {
        FakeRemote fake = new FakeRemote();
        fake.exitCode = 0; // like sh: the RC marker at the end of the output is authoritative
        fake.stdout = pipeWith("mv: permission denied\n__MS_RC_1__\n");
        ShizukuRemoteProcess process = newShizukuProcess(fake.proxy());

        ShellExecutor.Result result = ShellExecutor.runProcess(process, null, 2000);

        assertFalse(result.ok);
        assertEquals(1, result.exitCode);
        assertEquals("mv: permission denied", result.output);
    }

    @Test
    public void runProcessWithFakeShizukuTimeoutDestroysProcess() throws Exception {
        FakeRemote fake = new FakeRemote();
        fake.exitOnWait = false;
        fake.stdout = pipeWith("partial output");
        ShizukuRemoteProcess process = newShizukuProcess(fake.proxy());

        ShellExecutor.Result result = ShellExecutor.runProcess(process, null, 150);

        assertFalse(result.ok);
        assertTrue("Timed-out Shizuku process must be destroyed", fake.destroyed);
        assertEquals(1, fake.waitForTimeoutCalls.get());
    }

    @Test
    public void shizukuProcessTimeoutIsReported() throws Exception {
        FakeRemote fake = new FakeRemote();
        fake.exitOnWait = false;
        ShizukuRemoteProcess process = newShizukuProcess(fake.proxy());

        assertFalse(ShellExecutor.waitForExit(process, 100));
        assertEquals(1, fake.waitForTimeoutCalls.get());
        assertTrue(fake.running);
    }

    // ---- Helpers ----

    /**
     * Builds a ShizukuRemoteProcess without its constructor (the constructor links a binder
     * death recipient) and gives it a fake remote that behaves like the real server:
     * exitValue() throws while the command is running, and waitForTimeout() returns the result.
     */
    private static ShizukuRemoteProcess newShizukuProcess(Object remote) throws Exception {
        // Unsafe is not on the Android compile classpath, so load it by name at test runtime.
        Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
        Field unsafeField = unsafeClass.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        Object unsafe = unsafeField.get(null);
        Method allocateInstance = unsafeClass.getMethod("allocateInstance", Class.class);
        ShizukuRemoteProcess process =
                (ShizukuRemoteProcess) allocateInstance.invoke(unsafe, ShizukuRemoteProcess.class);
        Field remoteField = ShizukuRemoteProcess.class.getDeclaredField("remote");
        remoteField.setAccessible(true);
        remoteField.set(process, remote);
        return process;
    }

    private static ParcelFileDescriptor pipeWith(String text) throws Exception {
        File file = File.createTempFile("ms-stdout", ".txt");
        Files.write(file.toPath(), text.getBytes(StandardCharsets.UTF_8));
        file.deleteOnExit();
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    private static final class FakeRemote {
        final AtomicInteger waitForTimeoutCalls = new AtomicInteger();
        volatile boolean running = true;
        volatile boolean exitOnWait = true;
        volatile boolean destroyed;
        volatile int exitCode = 7;
        volatile ParcelFileDescriptor stdout;

        Object proxy() throws Exception {
            Class<?> iface = Class.forName("moe.shizuku.server.IRemoteProcess");
            assertNotNull(iface);
            return Proxy.newProxyInstance(iface.getClassLoader(), new Class<?>[]{iface},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "asBinder":
                                return null;
                            case "waitForTimeout":
                                waitForTimeoutCalls.incrementAndGet();
                                if (exitOnWait) {
                                    running = false;
                                }
                                return exitOnWait;
                            case "exitValue":
                                if (running) {
                                    // The binder turns the server's
                                    // IllegalThreadStateException into a plain RuntimeException.
                                    throw new RuntimeException("process hasn't exited");
                                }
                                return exitCode;
                            case "waitFor":
                                running = false;
                                return exitCode;
                            case "destroy":
                                running = false;
                                destroyed = true;
                                return null;
                            case "getInputStream":
                                return stdout;
                            case "alive":
                                return running;
                            default:
                                return null;
                        }
                    });
        }
    }
}
