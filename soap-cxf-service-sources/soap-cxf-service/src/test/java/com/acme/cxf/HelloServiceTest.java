package com.acme.cxf;

import com.acme.cxf.api.HelloService;
import com.acme.cxf.model.Person;
import jakarta.xml.ws.Service;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import javax.xml.namespace.QName;
import org.apache.cxf.Bus;
import org.apache.cxf.BusFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HelloServiceTest {
    private static Bus bus;
    private static String address;
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @BeforeAll
    static void startServer() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        address = "http://localhost:" + port + "/services/hello";
        bus = BusFactory.newInstance().createBus();
        Server.publish(bus, address, Map.of());
        Server.publish(bus, address + "-secure", Map.of("student", "secret123"));
    }

    @AfterAll
    static void stopServer() {
        if (bus != null) {
            bus.shutdown(true);
        }
    }

    @Test
    void clientReadsWsdlAndCallsBothOperations() throws Exception {
        Service service = Service.create(URI.create(address + "?wsdl").toURL(),
                new QName(HelloService.NAMESPACE, "HelloService"));
        HelloService port = service.getPort(HelloService.class);
        assertEquals("Bonjour, Karim", port.sayHello("Karim"));
        Person person = port.findPersonById("P-777");
        assertEquals("P-777", person.getId());
        assertEquals("Ada Lovelace", person.getName());
        assertEquals(36, person.getAge());
    }

    @Test
    void secureWsdlIsAccessible() throws Exception {
        HttpResponse<String> response = HTTP.send(
                HttpRequest.newBuilder(URI.create(address + "-secure?wsdl"))
                        .timeout(Duration.ofSeconds(10)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("HelloServicePort"));
    }

    @Test
    void validUsernameTokenIsAccepted() throws Exception {
        HttpResponse<String> response = callSecure(usernameToken("secret123"));
        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains("Bonjour, Karim"));
    }

    @Test
    void missingUsernameTokenProducesSoapFault() throws Exception {
        assertSoapFault(callSecure(""));
    }

    @Test
    void wrongPasswordProducesSoapFault() throws Exception {
        assertSoapFault(callSecure(usernameToken("incorrect")));
    }

    private static void assertSoapFault(HttpResponse<String> response) {
        assertEquals(500, response.statusCode(), response.body());
        assertTrue(response.body().contains("Fault"), response.body());
    }

    private static String usernameToken(String password) {
        return """
                <wsse:Security xmlns:wsse="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd">
                    <wsse:UsernameToken>
                        <wsse:Username>student</wsse:Username>
                        <wsse:Password Type="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordText">%s</wsse:Password>
                    </wsse:UsernameToken>
                </wsse:Security>
                """.formatted(password);
    }

    private static HttpResponse<String> callSecure(String header) throws Exception {
        String envelope = """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"
                               xmlns:api="http://api.cxf.acme.com/">
                    <soap:Header>%s</soap:Header>
                    <soap:Body><api:SayHello><name>Karim</name></api:SayHello></soap:Body>
                </soap:Envelope>
                """.formatted(header);
        HttpRequest request = HttpRequest.newBuilder(URI.create(address + "-secure"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "text/xml; charset=utf-8")
                .header("SOAPAction", "\"\"")
                .POST(HttpRequest.BodyPublishers.ofString(envelope))
                .build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
