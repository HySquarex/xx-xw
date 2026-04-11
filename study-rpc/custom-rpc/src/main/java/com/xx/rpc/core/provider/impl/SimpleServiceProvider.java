package com.xx.rpc.core.provider.impl;

import com.xx.rpc.core.ServiceDefinition;
import com.xx.rpc.core.provider.ServiceProvider;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SimpleServiceProvider implements ServiceProvider {
    public final static Map<String,Object> SERVICE_DEFINITIONS = new ConcurrentHashMap<>();

    @Override
    public void publishServiceDefinition(ServiceDefinition serviceDefinition) {
        List<String> rpcServiceName = serviceDefinition.getRpcServiceName();
        for (String name : rpcServiceName) {
            SERVICE_DEFINITIONS.put(name,serviceDefinition.getServices());
        }
    }

    @Override
    public Object getService(String rpcServerName) {
            Object service = SERVICE_DEFINITIONS.get(rpcServerName);
            if (service == null){
                throw new RuntimeException("没有找到对应的服务");
            }
            return service;
    }
}
