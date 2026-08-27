package pl.piomin.services.order.clients;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.hypertube.sdk.InvocationContext;
import com.hypertube.sdk.RuntimeBridge;

/**
 * Order-side product client. Internals call the remote product node's
 * Graftcode facade over WebSocket — the same topology as publishing the
 * order to RabbitMQ {@code orders-out} for product-service. Product data
 * lives only on that node.
 */
@Component
public class ProductClient {

	private static final String FACADE = "pl.piomin.services.product.ProductFacade";

	private final Logger log = LoggerFactory.getLogger(ProductClient.class);

	private final String productGraftHost;
	private volatile InvocationContext facade;

	public ProductClient(
			@Value("${product.graft.host:ws://localhost:19290/ws}") String productGraftHost) {
		this.productGraftHost = productGraftHost;
		log.info("Product Graftcode host {}", productGraftHost);
	}

	private InvocationContext facade() {
		if (facade == null) {
			synchronized (this) {
				if (facade == null) {
					log.info("Opening Graftcode WS to product at {}", productGraftHost);
					facade = RuntimeBridge.webSocket(
							new com.hypertube.utils.connectiondata.WsConnectionData(productGraftHost))
							.jvm().getType(FACADE).execute();
				}
			}
		}
		return facade;
	}

	/** PID of the remote product process (not this JVM). */
	public long hostPid() {
		Object value = facade().invokeStaticMethod("hostPid").execute().getValue();
		return ((Number) value).longValue();
	}

	public ProductDto findById(long id) {
		InvocationContext one = facade().invokeStaticMethod("findById", Long.valueOf(id)).execute();
		return toProduct(one);
	}

	public ProductDto[] find(long[] ids) {
		InvocationContext result = facade().invokeStaticMethod("find", ids).execute();
		int size = ((Number) result.getSize().execute().getValue()).intValue();
		ProductDto[] list = new ProductDto[size];
		for (int i = 0; i < size; i++) {
			list[i] = toProduct(result.getIndex(Integer.valueOf(i)).execute());
		}
		return list;
	}

	public String process(long[] productIds) {
		Object value = facade().invokeStaticMethod("process", productIds).execute().getValue();
		return (String) value;
	}

	private ProductDto toProduct(InvocationContext product) {
		long id = ((Number) product.getInstanceField("id").execute().getValue()).longValue();
		String name = (String) product.getInstanceField("name").execute().getValue();
		int price = ((Number) product.getInstanceField("price").execute().getValue()).intValue();
		int count = ((Number) product.getInstanceField("count").execute().getValue()).intValue();
		return new ProductDto(id, name, price, count);
	}

}
