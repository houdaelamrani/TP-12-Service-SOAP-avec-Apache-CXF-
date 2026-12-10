package com.acme.cxf;

import com.acme.cxf.impl.HelloServiceImpl;
import com.acme.cxf.security.UTPasswordCallback;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import org.apache.cxf.Bus;
import org.apache.cxf.BusFactory;
import org.apache.cxf.jaxws.JaxWsServerFactoryBean;
import org.apache.cxf.ws.security.wss4j.WSS4JInInterceptor;
import org.apache.wss4j.common.ConfigurationConstants;

public final class Server {
    public static void main(String[] args) throws InterruptedException {
        int port = Integer.getInteger("soap.port", 8080);
        String baseUrl = "http://localhost:" + port + "/services/hello";
        Bus bus = BusFactory.newInstance().createBus();
        try {
            publish(bus, baseUrl, Map.of());
            publish(bus, baseUrl + "-secure", Map.of("student", "secret123"));
            System.out.println("WSDL HTTP         " + baseUrl + "?wsdl");
            System.out.println("WSDL UsernameToken " + baseUrl + "-secure?wsdl");
            new CountDownLatch(1).await();
        } finally {
            bus.shutdown(true);
        }
    }

    static org.apache.cxf.endpoint.Server publish(Bus bus, String address, Map<String, String> users) {
        JaxWsServerFactoryBean factory = new JaxWsServerFactoryBean();
        factory.setBus(bus);
        factory.setServiceBean(new HelloServiceImpl());
        factory.setAddress(address);
        if (!users.isEmpty()) {
            factory.getInInterceptors().add(new WSS4JInInterceptor(Map.of(
                    ConfigurationConstants.ACTION, ConfigurationConstants.USERNAME_TOKEN,
                    ConfigurationConstants.PASSWORD_TYPE, "PasswordText",
                    ConfigurationConstants.PW_CALLBACK_REF, new UTPasswordCallback(users))));
        }
        return factory.create();
    }
}
