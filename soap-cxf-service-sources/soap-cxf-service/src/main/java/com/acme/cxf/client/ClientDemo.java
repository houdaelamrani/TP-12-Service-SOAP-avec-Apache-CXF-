package com.acme.cxf.client;

import com.acme.cxf.api.HelloService;
import com.acme.cxf.model.Person;
import jakarta.xml.ws.Service;
import java.net.URI;
import java.net.URL;
import javax.xml.namespace.QName;

public final class ClientDemo {
    public static void main(String[] args) throws Exception {
        int portNumber = Integer.getInteger("soap.port", 8080);
        URL wsdl = URI.create("http://localhost:" + portNumber + "/services/hello?wsdl").toURL();
        Service service = Service.create(wsdl, new QName(HelloService.NAMESPACE, "HelloService"));
        HelloService port = service.getPort(HelloService.class);
        System.out.println(port.sayHello("ClientJava"));
        Person person = port.findPersonById("P-777");
        System.out.printf("%s — %s, %d ans%n", person.getId(), person.getName(), person.getAge());
    }
}
