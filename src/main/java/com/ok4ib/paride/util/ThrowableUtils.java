package com.ok4ib.paride.util;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Objects;
import java.util.Set;

public final class ThrowableUtils {

    private ThrowableUtils() {
    }

    public static boolean hasCause(Throwable root, Class<? extends Throwable> targetType) {
        Objects.requireNonNull(targetType, "targetType must not be null");
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        Throwable current = root;
        while (current != null && visited.add(current)) {
            if (targetType.isInstance(current)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}