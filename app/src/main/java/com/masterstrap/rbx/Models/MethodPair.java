package com.masterstrap.rbx.Models;

import java.lang.reflect.Method;

/** Reflection pair used by the generic settings UI components (ported from upstream). */
public final class MethodPair {
    public final Method getMethod;
    public final Method setMethod;

    public MethodPair(Method getMethod, Method setMethod) {
        this.getMethod = getMethod;
        this.setMethod = setMethod;
    }
}
