package com.xx.rpc.server;

import com.xx.rpc.core.ServiceDefinition;

import java.io.IOException;

public interface RpcServer {

    public void startServer() throws IOException;

    public void publishService(ServiceDefinition serviceDefinition);
}
