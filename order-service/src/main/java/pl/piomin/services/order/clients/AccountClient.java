package pl.piomin.services.order.clients;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.hypertube.sdk.InvocationContext;
import com.hypertube.sdk.RuntimeBridge;

/**
 * Order-side account client. Internals call the remote account node's
 * Graftcode facade over WebSocket — the same topology as publishing the
 * order to RabbitMQ {@code orders-out} for account-service. Account data
 * lives only on that node.
 */
@Component
public class AccountClient {

	private static final String FACADE = "pl.piomin.services.account.AccountFacade";

	private final Logger log = LoggerFactory.getLogger(AccountClient.class);

	private final String accountGraftHost;
	private volatile InvocationContext facade;

	public AccountClient(
			@Value("${account.graft.host:ws://localhost:19280/ws}") String accountGraftHost) {
		this.accountGraftHost = accountGraftHost;
		log.info("Account Graftcode host {}", accountGraftHost);
	}

	private InvocationContext facade() {
		if (facade == null) {
			synchronized (this) {
				if (facade == null) {
					log.info("Opening Graftcode WS to account at {}", accountGraftHost);
					facade = RuntimeBridge.webSocket(
							new com.hypertube.utils.connectiondata.WsConnectionData(accountGraftHost))
							.jvm().getType(FACADE).execute();
				}
			}
		}
		return facade;
	}

	/** PID of the remote account process (not this JVM). */
	public long hostPid() {
		Object value = facade().invokeStaticMethod("hostPid").execute().getValue();
		return ((Number) value).longValue();
	}

	public AccountDto findById(long id) {
		InvocationContext one = facade().invokeStaticMethod("findById", Long.valueOf(id)).execute();
		return toAccount(one);
	}

	public AccountDto[] findByCustomer(long customerId) {
		InvocationContext result = facade().invokeStaticMethod("findByCustomer", Long.valueOf(customerId)).execute();
		int size = ((Number) result.getSize().execute().getValue()).intValue();
		AccountDto[] list = new AccountDto[size];
		for (int i = 0; i < size; i++) {
			list[i] = toAccount(result.getIndex(Integer.valueOf(i)).execute());
		}
		return list;
	}

	public String process(long customerId, int price) {
		Object value = facade().invokeStaticMethod("process", Long.valueOf(customerId), Integer.valueOf(price))
				.execute().getValue();
		return (String) value;
	}

	private AccountDto toAccount(InvocationContext account) {
		long id = ((Number) account.getInstanceField("id").execute().getValue()).longValue();
		String number = (String) account.getInstanceField("number").execute().getValue();
		int balance = ((Number) account.getInstanceField("balance").execute().getValue()).intValue();
		long customerId = ((Number) account.getInstanceField("customerId").execute().getValue()).longValue();
		return new AccountDto(id, number, balance, customerId);
	}

}
