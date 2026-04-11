package com.xx.rpc.server.handler;

import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.StrUtil;
import com.xx.rpc.core.dto.RpcRequest;
import com.xx.rpc.core.dto.RpcResp;
import com.xx.rpc.core.provider.ServiceProvider;
import lombok.extern.slf4j.Slf4j;

import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Method;
import java.net.Socket;

@Slf4j
public class RpcReqHandler implements Runnable{
    private Socket socket;
    private ServiceProvider serviceProvider;

    public RpcReqHandler(Socket socket, ServiceProvider serviceProvider){
        this.socket = socket;
        this.serviceProvider = serviceProvider;
    }

    public void handler(Socket socket, ServiceProvider serviceProvider){
        RpcRequest rpcRequest = null;
        try (socket){
            ObjectInputStream inputStream = new ObjectInputStream(socket.getInputStream());
            rpcRequest = (RpcRequest) inputStream.readObject();
            log.info("收到请求：{}", rpcRequest);

            // 处理请求
            String rpcServiceName = rpcRequest.getRpcServiceName();
            Object service = serviceProvider.getService(rpcServiceName);

            Method method = service.getClass().getMethod(rpcRequest.getMethodName(), rpcRequest.getParameterTypes());
            Object result = method.invoke(service, rpcRequest.getParameters());
            RpcResp<?> rpcResp = RpcResp.success(rpcRequest.getRequestId(), result);

            ObjectOutputStream objectOutputStream = new ObjectOutputStream(socket.getOutputStream());
            objectOutputStream.writeObject(rpcResp);
            objectOutputStream.flush();
        } catch (Exception e) {
            log.error("服务端异常：{}", e.getMessage());

                RpcResp<String> failResp = RpcResp.fail(StrUtil.nullToDefault(rpcRequest.getRequestId(), UUID.fastUUID().toString()), "500", "服务端异常");

        }


    }

    @Override
    public void run() {
        handler(socket, serviceProvider);
    }
}
