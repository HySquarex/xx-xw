package com.xx.rpc.core.dto;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class RpcRequest implements Serializable {
    private String requestId;
    private String rpcServiceName;
    private String interfaceName;
    private String methodName;
    private Object[] parameters;
    private Class<?>[] parameterTypes;
    private String version;
    private String group;

    public RpcRequest(String requestId, String interfaceName, String methodName, Object[] parameters, Class<?>[] parameterTypes, String version, String group) {
        this.requestId = requestId;
        this.interfaceName = interfaceName;
        this.methodName = methodName;
        this.parameters = parameters;
        this.parameterTypes = parameterTypes;
        this.version = version;
        this.group = group;
    }

    public String getRpcServiceName() {
        return interfaceName+ StrUtil.nullToDefault(group,"")+ StrUtil.nullToDefault(version,"");
    }


}
