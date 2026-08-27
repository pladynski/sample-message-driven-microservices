package pl.piomin.services.order.messaging;

import org.springframework.stereotype.Service;

import pl.piomin.services.messaging.Order;
import pl.piomin.services.order.clients.AccountClient;
import pl.piomin.services.order.clients.ProductClient;

/**
 * Outbound order call. Originally published to RabbitMQ {@code orders-out}
 * (consumed by account-service and product-service). Now calls those same
 * processes via Graftcode on localhost:19280 / 19290. {@link pl.piomin.services.order.controller.OrderController}
 * still calls {@link #send(Order)}.
 */
@Service
public class OrderSender {

	private final AccountClient accounts;
	private final ProductClient products;

	public OrderSender(AccountClient accounts, ProductClient products) {
		this.accounts = accounts;
		this.products = products;
	}

	public boolean send(Order order) {
		long[] productIds = toArray(order.getProductIds());
		products.process(productIds);
		accounts.process(order.getCustomerId(), order.getPrice());
		return true;
	}

	private static long[] toArray(java.util.List<Long> ids) {
		if (ids == null) {
			return new long[0];
		}
		long[] raw = new long[ids.size()];
		for (int i = 0; i < ids.size(); i++) {
			raw[i] = ids.get(i).longValue();
		}
		return raw;
	}

}
