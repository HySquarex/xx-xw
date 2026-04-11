package com.xx.rpc.core.provider;

import com.xx.rpc.core.ServiceDefinition;

public interface ServiceProvider {
    public void publishServiceDefinition(ServiceDefinition serviceDefinition);

    Object getService(String rpcServerName);
}
