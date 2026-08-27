import pl.piomin.services.order.clients.AccountClient;
import pl.piomin.services.order.clients.AccountDto;
import pl.piomin.services.order.clients.ProductClient;
import pl.piomin.services.order.clients.ProductDto;

/**
 * Separate-JVM caller. Talks to account/product Graftcode nodes over WS.
 * Must not load AccountApplication / ProductApplication / their repositories.
 */
public class SmokeRemote {

	public static void main(String[] args) {
		long callerPid = ProcessHandle.current().pid();
		String accountHost = env("ACCOUNT_GRAFT_HOST", "ws://localhost:19280/ws");
		String productHost = env("PRODUCT_GRAFT_HOST", "ws://localhost:19290/ws");
		System.out.println("== Graftcode min smoke (remote nodes, original repos) ==");
		System.out.println("caller pid          = " + callerPid);
		System.out.println("account host        = " + accountHost);
		System.out.println("product host        = " + productHost);

		AccountClient account = new AccountClient(accountHost);
		ProductClient product = new ProductClient(productHost);

		long accountPid = account.hostPid();
		long productPid = product.hostPid();
		System.out.println("account.hostPid()   = " + accountPid);
		System.out.println("product.hostPid()   = " + productPid);

		if (accountPid == callerPid) {
			fail("account.hostPid() equals caller pid — call stayed in-process");
		}
		if (productPid == callerPid) {
			fail("product.hostPid() equals caller pid — call stayed in-process");
		}
		if (accountPid == productPid) {
			fail("account and product share a pid — they must be two nodes");
		}

		AccountDto[] accounts = account.findByCustomer(1L);
		System.out.println("AccountClient.findByCustomer(1) length = " + accounts.length);
		if (accounts.length < 1) {
			fail("expected AccountConfig seed accounts for customer 1");
		}
		System.out.println("AccountClient.findByCustomer(1)[0] number=" + accounts[0].number
				+ " balance=" + accounts[0].balance);
		if (accounts[0].balance != 50000) {
			fail("expected AccountConfig seed balance 50000, got " + accounts[0].balance);
		}

		ProductDto item = product.findById(1L);
		System.out.println("ProductClient.findById(1) name=" + item.name + " price=" + item.price
				+ " count=" + item.count);
		if (!"Test1".equals(item.name) || item.price != 1000) {
			fail("expected ProductConfig seed Test1 @ 1000, got " + item.name + " @ " + item.price);
		}

		System.out.println("REMOTE PROOF: caller pid=" + callerPid + " account pid=" + accountPid
				+ " product pid=" + productPid
				+ " — AccountClient/ProductClient crossed WS to other processes.");
		System.out.println("SMOKE TEST PASSED");
		System.exit(0);
	}

	private static String env(String key, String fallback) {
		String value = System.getenv(key);
		if (value == null || value.trim().isEmpty()) {
			return fallback;
		}
		return value.trim();
	}

	private static void fail(String message) {
		System.out.println("SMOKE TEST FAILED: " + message);
		throw new IllegalStateException(message);
	}

}
