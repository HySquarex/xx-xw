package com.xx.rpc.server.service;

import com.xx.rpc.core.ServiceDefinition;
import com.xx.rpc.server.RpcServer;
import com.xx.rpc.server.socket.RpcServerSocketImpl;

import java.io.IOException;

public class ServerMain {
    public static void main(String[] args) throws IOException {
        RpcServer rpcServer = new RpcServerSocketImpl(8080);
        ServiceDefinition serviceDefinition = new ServiceDefinition();
        serviceDefinition.setServices(new UserServiceImpl());
        rpcServer.publishService(serviceDefinition);
        rpcServer.startServer();
    }
}
