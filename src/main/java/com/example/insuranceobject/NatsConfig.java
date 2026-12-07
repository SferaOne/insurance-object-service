package com.example.insuranceobject;
import io.nats.client.*; import io.nats.client.api.*; import org.springframework.beans.factory.annotation.Value; import org.springframework.context.annotation.*; import java.time.Duration;
@Configuration class NatsConfig { static final String STREAM="INSURANCE_OBJECT_INTEGRATION",CREATE="insurance-object.create.requested",RESOLVED="insurance-object.resolved";
 @Bean(destroyMethod="close") Connection nats(@Value("${app.nats.url}")String u)throws Exception{return Nats.connect(u);} @Bean JetStream js(Connection c)throws Exception{ensure(c);return c.jetStream();}
 static void ensure(Connection c)throws Exception{var m=c.jetStreamManagement();try{m.getStreamInfo(STREAM);}catch(Exception e){try{m.addStream(StreamConfiguration.builder().name(STREAM).subjects(CREATE,RESOLVED).storageType(StorageType.File).retentionPolicy(RetentionPolicy.Limits).maxAge(Duration.ofDays(7)).build());}catch(Exception ignored){}}}
}
