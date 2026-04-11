package com.xx.rpc.core.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class RpcResp<T> implements Serializable {
    private String reqId;
    private String code;
    private String msg;
    private T data;

    public static <T> RpcResp<T> success(String reqId, T data){
        RpcResp<T> rpcResp = new RpcResp<>();
        rpcResp.setReqId(reqId);
        rpcResp.setCode("200");
        rpcResp.setData(data);
        return rpcResp;
    }
    public static <T> RpcResp<T> fail(String reqId, String code, String msg){
        RpcResp<T> rpcResp = new RpcResp<>();
        rpcResp.setReqId(reqId);
        rpcResp.setCode(code);
        rpcResp.setMsg(msg);
        return rpcResp;
    }
}
