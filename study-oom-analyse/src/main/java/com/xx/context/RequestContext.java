package com.xx.context;

public class RequestContext {
    private static final ThreadLocal<byte[]> context = new ThreadLocal<>();

    public static void setContext() {
        byte[] buffer = new byte[1024*10];
        context.set(buffer);
    }




}
