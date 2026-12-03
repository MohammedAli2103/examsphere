package com.examsphere.modules.common;

public final class TestEntitySupport {

    private TestEntitySupport() {
    }

    public static void setId(Object entity, Long id) {
        Class<?> current = entity.getClass();
        while (current != null) {
            try {
                var field = current.getDeclaredField("id");
                field.setAccessible(true);
                field.set(entity, id);
                return;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        throw new IllegalArgumentException("No id field found on " + entity.getClass());
    }
}
