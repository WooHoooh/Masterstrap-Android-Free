import test from "node:test";
import assert from "node:assert/strict";

import worker from "../src/index.js";

test("version.json endpoint returns uncached version JSON", async () => {
  const response = await worker.fetch(
    new Request("https://example.com/version.json"), {});
  const body = await response.json();

  assert.equal(response.status, 200);
  assert.equal(body.version, "1.0.0");
  assert.match(response.headers.get("cache-control"), /no-store/);
  assert.equal(
    body.download_url,
    "https://github.com/WooHoooh/Masterstrap-Android-Free/releases/latest");
});

test("legacy version endpoint remains available", async () => {
  const response = await worker.fetch(
    new Request("https://example.com/version"), {});
  const body = await response.json();

  assert.equal(response.status, 200);
  assert.equal(body.version, "1.0.0");
});

test("root and /version return the same manifest", async () => {
  const root = await worker.fetch(new Request("https://example.com/"), {});
  const version = await worker.fetch(new Request("https://example.com/version"), {});
  assert.equal(root.status, 200);
  assert.deepEqual(await root.json(), await version.json());
});

test("HEAD returns headers without a body", async () => {
  const response = await worker.fetch(
    new Request("https://example.com/version", { method: "HEAD" }), {});
  assert.equal(response.status, 200);
  assert.equal(await response.text(), "");
});

test("health endpoint reports ok", async () => {
  const response = await worker.fetch(new Request("https://example.com/health"), {});
  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { status: "ok" });
});

test("unknown paths return 404", async () => {
  const response = await worker.fetch(new Request("https://example.com/nope"), {});
  assert.equal(response.status, 404);
});

test("write methods are rejected", async () => {
  const response = await worker.fetch(
    new Request("https://example.com/version", { method: "POST" }), {});
  assert.equal(response.status, 405);
});

test("OPTIONS returns CORS preflight", async () => {
  const response = await worker.fetch(
    new Request("https://example.com/version", { method: "OPTIONS" }), {});
  assert.equal(response.status, 204);
  assert.equal(response.headers.get("access-control-allow-origin"), "*");
});
