package com.xx.rpc.core;

import cn.hutool.core.util.StrUtil;
import lombok.Data;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Data
public class ServiceDefinition {
    private String version;
    private String group;
    private Object services;

   public List<String> getRpcServiceName(){
       Class<?>[] interfaces = services.getClass().getInterfaces();
       return Arrays.stream(interfaces)
               .map(Class::getCanonicalName)
               .map(name->name+ StrUtil.nullToDefault(this.getGroup(),"") +StrUtil.nullToDefault(getVersion(),""))
               .collect(Collectors.toList());

   }

}
