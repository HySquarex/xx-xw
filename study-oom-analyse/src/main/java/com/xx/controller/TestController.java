package com.xx.controller;

import com.xx.pojo.BigObject;
import com.xx.service.ThreadPoolLeakService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/test")
public class TestController {
    
    private final ThreadPoolLeakService leakService = new ThreadPoolLeakService();
    
    @RequestMapping("/hello")
    public String hello() {
        return "Hello";
    }

    @RequestMapping("/export")
    public String export() throws InterruptedException {
        List<BigObject> bigObjects = new ArrayList<>();
        // 模拟导出功能，创建大量对象但不释放
        for (int i = 0; i < 100000; i++) {
            Thread.sleep(100);
           bigObjects.add(BigObject.getInstance());
        }
        return "Exported";
    }
    /**
     * 模拟线程池泄漏的接口
     * 每次请求都会创建新的线程池但不关闭
     * 
     * @param count 每个请求创建的线程池数量
     * @param dataSize 每个任务持有的数据大小（KB）
     */
    @RequestMapping("/leak")
    public String leakThreadPool(
        @RequestParam(defaultValue = "5") int count,
        @RequestParam(defaultValue = "1024") int dataSize) throws Exception {


            leakService.executeTaskWithData("taskid", dataSize);
            return "success";

    }


    

}
