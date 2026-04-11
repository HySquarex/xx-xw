package com.xx.rpc.client.socket;

import com.xx.rpc.client.RpcClient;
import com.xx.rpc.core.dto.RpcRequest;
import com.xx.rpc.core.dto.RpcResp;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

@AllArgsConstructor
public class RpcClientSocketImpl implements RpcClient {
    private String host="127.0.0.1";
    private int port=8080;

    public RpcResp<?> sendReq(RpcRequest request){
        try (Socket socket = new Socket(host, port)) {
            ObjectOutputStream outputStream = new ObjectOutputStream(socket.getOutputStream());
            outputStream.writeObject(request);
            outputStream.flush();

            ObjectInputStream is = new ObjectInputStream(socket.getInputStream());
            RpcResp<?> resp = (RpcResp<?>) is.readObject();
            return resp;
        } catch (IOException | ClassNotFoundException e) {
            e.printStackTrace();
            return RpcResp.fail(request.getRequestId(), "500", "请求失败");
        }
    }
}
