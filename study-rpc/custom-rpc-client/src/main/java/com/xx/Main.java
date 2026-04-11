package com.xx;

import com.xx.rpc.api.User;
import com.xx.rpc.api.UserService;
import com.xx.rpc.client.proxy.RpcClientProxy;
import lombok.extern.slf4j.Slf4j;


@Slf4j
public class Main {
    public static void main(String[] args) {
        RpcClientProxy rpcClientProxy = new RpcClientProxy("localhost",8080);
        UserService userService = rpcClientProxy.getProxy(UserService.class);
        for (int i = 0; i < 100; i++) {
            User userById = userService.getUserById(1);
            log.info("查询到用户：{}", userById);
        }
        User userById = userService.getUserById(1);


    }
}