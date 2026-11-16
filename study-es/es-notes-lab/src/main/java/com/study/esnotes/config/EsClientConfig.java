package com.study.esnotes.config;


import co.elastic.clients.json.JsonpUtils;
import co.elastic.clients.transport.TransportUtils;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.HttpHost;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.conn.ssl.NoopHostnameVerifier;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.ssl.SSLContexts;
import org.elasticsearch.client.RestClient;
import org.springframework.beans.BeansException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.databind.ObjectMapper;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;
import co.elastic.clients.transport.ElasticsearchTransport;
import co.elastic.clients.transport.rest_client.RestClientTransport;
import org.springframework.util.Assert;

import javax.net.ssl.SSLContext;
import java.security.KeyManagementException;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@Configuration
public class EsClientConfig implements ApplicationRunner,ApplicationContextAware{

    private ApplicationContext applicationContext;

    @Bean
    public ElasticsearchClient esClient() throws NoSuchAlgorithmException, KeyStoreException, KeyManagementException {
        HttpHost httpHost = HttpHost.create("https://127.0.0.1:9200");

        // 有证书就这么写
        //SSLContext sslContext = TransportUtils.sslContextFromHttpCaCrt(new File("filepath"));

            // 信任任意服务端证书。也就是不验证es服务器办法的证书
            SSLContext sslContext = SSLContexts.custom()
                    .loadTrustMaterial((chain, authType) -> true)
                    .build();

            // 这是配置es服务器怎么验证客户端连接
            BasicCredentialsProvider credentials = new BasicCredentialsProvider();
            //AuthScope.ANY 表示这些凭据适用于该客户端遇到的任意认证范围。认证范围可以涉及主机、端口、realm 等条件。
            credentials.setCredentials(
                    AuthScope.ANY,
                    new UsernamePasswordCredentials("elastic", "elastic"));


            RestClient restClient = RestClient.builder(httpHost)
                    // 在callback中修改http配置
                    .setHttpClientConfigCallback(http -> http
                            .setSSLContext(sslContext)
                            .setDefaultCredentialsProvider(credentials))
                    .build();


        // i创建时间格式化器，添加jackson 对时间的支持
        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        JavaTimeModule timeModule = new JavaTimeModule();
        timeModule.addSerializer(
                LocalDateTime.class, new LocalDateTimeSerializer(formatter));
        timeModule.addDeserializer(
                LocalDateTime.class, new LocalDateTimeDeserializer(formatter));

        // 配置json序列化器
        ObjectMapper esObjectMapper = new ObjectMapper()
                .registerModule(timeModule)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        JacksonJsonpMapper jacksonJsonpMapper =
                new JacksonJsonpMapper(esObjectMapper);




        // 创建传输层
        ElasticsearchTransport elasticsearchTransport = new RestClientTransport(restClient,jacksonJsonpMapper);

        // 创建客户端
        ElasticsearchClient elasticsearchClient = new ElasticsearchClient(elasticsearchTransport);
        return elasticsearchClient;
    }


    @Override
    public void run(ApplicationArguments args) throws Exception {
        ElasticsearchClient client = applicationContext.getBean(ElasticsearchClient.class);
        log.info("ES 请求 method=GET path=/");
        var response = client.info();
        log.info("ES 响应={}", JsonpUtils.toJsonString(
                response, client._jsonpMapper()));
        Assert.isTrue("8.19.25".equals(response.version().number()),"");
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }
}
