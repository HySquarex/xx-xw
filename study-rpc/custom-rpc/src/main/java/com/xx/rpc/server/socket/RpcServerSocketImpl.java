package com.xx.rpc.server.socket;

import com.xx.rpc.core.ServiceDefinition;
import com.xx.rpc.core.dto.RpcRequest;
import com.xx.rpc.core.dto.RpcResp;
import com.xx.rpc.core.provider.ServiceProvider;
import com.xx.rpc.core.provider.impl.SimpleServiceProvider;
import com.xx.rpc.server.RpcServer;
import com.xx.rpc.server.handler.RpcReqHandler;
import com.xx.rpc.util.ThreadPoolUtils;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Method;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;

@Slf4j
public class RpcServerSocketImpl implements RpcServer {
    private final int port;
    private final ServiceProvider serviceProvider;
    private final ExecutorService executorService ;

    public RpcServerSocketImpl(int port) {
        this.port = port;
        this.serviceProvider = new SimpleServiceProvider();
        executorService = ThreadPoolUtils.createIoIntensiveThreadPool("rpc-server");
    }
    public void startServer() {
        Socket socket = null;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while ((socket = serverSocket.accept()) != null) {
                executorService.submit(new RpcReqHandler(socket, serviceProvider));
            }
        } catch (Exception e) {
            log.error("服务端异常：{}", e.getMessage());
        }
    }

    public void publishService(ServiceDefinition serviceDefinition){
       serviceProvider.publishServiceDefinition(serviceDefinition);
    }
}
