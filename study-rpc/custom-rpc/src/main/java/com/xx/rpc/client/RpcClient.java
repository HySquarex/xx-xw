package com.xx.rpc.client;

import com.xx.rpc.core.dto.RpcRequest;
import com.xx.rpc.core.dto.RpcResp;

public interface RpcClient {
    public RpcResp<?> sendReq(RpcRequest request);
}
