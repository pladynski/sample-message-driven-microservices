package pl.piomin.services.account;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;

import pl.piomin.services.account.config.AccountConfig;
import pl.piomin.services.account.model.Account;
import pl.piomin.services.account.repository.AccountRepository;

/**
 * Public Graftcode contract for account. Runs in the account process.
 * Bootstraps the original {@link AccountConfig} so {@link AccountRepository}
 * and its seed data live in THIS JVM — not a second copy inside order.
 */
public class AccountFacade {

	private static final Object LOCK = new Object();
	private static volatile AccountRepository repository;

	private static final String[] APP_ARGS = new String[] {
			"--spring.main.web-application-type=none",
			"--spring.main.banner-mode=off",
			"--server.port=0",
			"--eureka.client.enabled=false",
			"--eureka.client.register-with-eureka=false",
			"--eureka.client.fetch-registry=false",
			"--spring.cloud.stream.enabled=false",
			"--spring.cloud.function.enabled=false",
			"--spring.cloud.function.autodetect=false",
			"--spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.amqp.RabbitAutoConfiguration" };

	public static long hostPid() {
		return ProcessHandle.current().pid();
	}

	private static AccountRepository repo() {
		if (repository != null) {
			return repository;
		}
		synchronized (LOCK) {
			if (repository == null) {
				try {
					System.out.println("[account pid=" + hostPid()
							+ "] bootstrapping original AccountConfig / AccountRepository in this process");
					Thread.currentThread().setContextClassLoader(AccountConfig.class.getClassLoader());
					SpringApplication app = new SpringApplication(AccountConfig.class);
					app.setWebApplicationType(WebApplicationType.NONE);
					app.setRegisterShutdownHook(false);
					app.setBannerMode(Banner.Mode.OFF);
					ConfigurableApplicationContext ctx = app.run(APP_ARGS);
					repository = ctx.getBean(AccountRepository.class);
					System.out.println("[account pid=" + hostPid()
							+ "] AccountConfig ready, sample=" + repository.findById(1L).getNumber());
				} catch (Throwable ex) {
					ex.printStackTrace(System.err);
					AccountRepository fallback = new AccountRepository();
					fallback.add(new Account("1234567890", 50000, 1L));
					fallback.add(new Account("1234567891", 50000, 1L));
					fallback.add(new Account("1234567892", 0, 1L));
					fallback.add(new Account("1234567893", 50000, 2L));
					fallback.add(new Account("1234567894", 0, 2L));
					fallback.add(new Account("1234567895", 50000, 2L));
					fallback.add(new Account("1234567896", 0, 3L));
					fallback.add(new Account("1234567897", 50000, 3L));
					fallback.add(new Account("1234567898", 50000, 3L));
					repository = fallback;
					System.out.println("[account pid=" + hostPid()
							+ "] Spring bootstrap failed, using AccountRepository fallback with AccountConfig seed");
				}
			}
		}
		return repository;
	}

	public static AccountDto findById(long id) {
		System.out.println("[account pid=" + hostPid() + "] findById(" + id + ")");
		return AccountDto.from(repo().findById(Long.valueOf(id)));
	}

	public static AccountDto[] findByCustomer(long customerId) {
		System.out.println("[account pid=" + hostPid() + "] findByCustomer(" + customerId + ")");
		List<Account> found = repo().findByCustomer(Long.valueOf(customerId));
		ArrayList<AccountDto> list = new ArrayList<AccountDto>();
		for (Account account : found) {
			list.add(AccountDto.from(account));
		}
		return list.toArray(new AccountDto[0]);
	}

	public static AccountDto[] find(long[] ids) {
		ArrayList<Long> wanted = new ArrayList<Long>();
		for (int i = 0; i < ids.length; i++) {
			wanted.add(Long.valueOf(ids[i]));
		}
		List<Account> found = repo().find(wanted);
		ArrayList<AccountDto> list = new ArrayList<AccountDto>();
		for (Account account : found) {
			list.add(AccountDto.from(account));
		}
		return list.toArray(new AccountDto[0]);
	}

	public static AccountDto update(long id, int balance) {
		Account account = repo().findById(Long.valueOf(id));
		account.setBalance(balance);
		return AccountDto.from(repo().update(account));
	}

	public static AccountDto withdraw(long id, int amount) {
		Account account = repo().findById(Long.valueOf(id));
		account.setBalance(account.getBalance() - amount);
		return AccountDto.from(repo().update(account));
	}

	/**
	 * Same logic as {@code AccountService.process}: first account of the customer,
	 * withdraw if the balance covers {@code price}. Mutates the repository in this
	 * process. Returns {@code ACCEPTED} or {@code REJECTED}.
	 */
	public static String process(long customerId, int price) {
		System.out.println("[account pid=" + hostPid() + "] process(customerId=" + customerId + ", price=" + price + ")");
		List<Account> accounts = repo().findByCustomer(Long.valueOf(customerId));
		Account account = accounts.get(0);
		if (price <= account.getBalance()) {
			account.setBalance(account.getBalance() - price);
			return "ACCEPTED";
		}
		return "REJECTED";
	}

}
