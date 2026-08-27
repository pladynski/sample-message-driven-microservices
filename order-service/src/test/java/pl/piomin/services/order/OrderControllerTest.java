package pl.piomin.services.order;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pl.piomin.services.messaging.Order;
import pl.piomin.services.messaging.OrderStatus;
import pl.piomin.services.order.clients.AccountClient;
import pl.piomin.services.order.clients.ProductClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@AutoConfigureTestRestTemplate
public class OrderControllerTest {

	@Autowired
	TestRestTemplate template;

	@MockitoBean
	AccountClient accountClient;

	@MockitoBean
	ProductClient productClient;

	@Container
	@ServiceConnection
	static final RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:4")
			.withExposedPorts(5672);

	@BeforeEach
	public void stubs() {
		when(accountClient.process(anyLong(), anyInt())).thenReturn("ACCEPTED");
		when(productClient.process(any(long[].class))).thenReturn("ACCEPTED");
	}

	@Test
	public void testOrder() throws InterruptedException {
		Order order = new Order();
		order.setStatus(OrderStatus.NEW);
		order.setCustomerId(1L);
		order.setProductIds(List.of(1L, 2L, 3L));
		order.setPrice(1000);
		order = template.postForObject("/", order, Order.class);
		assertNotNull(order);
		assertNotNull(order.getId());
		assertEquals(OrderStatus.PROCESSING, order.getStatus());
	}
	
}
