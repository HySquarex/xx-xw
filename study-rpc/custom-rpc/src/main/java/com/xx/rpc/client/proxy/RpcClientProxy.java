package com.xx.rpc.client.proxy;

import com.xx.rpc.client.RpcClient;
import com.xx.rpc.client.socket.RpcClientSocketImpl;
import com.xx.rpc.core.ServiceDefinition;
import com.xx.rpc.core.dto.RpcRequest;
import com.xx.rpc.core.dto.RpcResp;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

public class RpcClientProxy implements InvocationHandler {
    private String host;
    private Integer port;
    private ServiceDefinition serviceDefinition;
    private RpcClient rpcClient;

    public RpcClientProxy(String host, Integer port) {
        this(new RpcClientSocketImpl(host, port),new ServiceDefinition());
    }

    public RpcClientProxy(String host, Integer port,ServiceDefinition serviceDefinition) {
        this(new RpcClientSocketImpl(host,port), serviceDefinition);
    }


    public RpcClientProxy(RpcClient rpcClient, ServiceDefinition serviceDefinition) {
        this.rpcClient = rpcClient;
        this.serviceDefinition = serviceDefinition;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        RpcRequest rpcRequest = new RpcRequest();
        rpcRequest.setInterfaceName(method.getDeclaringClass().getCanonicalName());
        rpcRequest.setMethodName(method.getName());
        rpcRequest.setParameters(args);
        rpcRequest.setParameterTypes(method.getParameterTypes());
        rpcRequest.setVersion(serviceDefinition.getVersion());
        rpcRequest.setGroup(serviceDefinition.getGroup());
        RpcResp<?> rpcResp = rpcClient.sendReq(rpcRequest);
        return rpcResp.getData();
    }

    @SuppressWarnings("unchecked")
    public <T> T getProxy(Class<T> interfaceClass){
        return (T) Proxy.newProxyInstance(interfaceClass.getClassLoader(),new Class[]{interfaceClass},this);
    }
}
