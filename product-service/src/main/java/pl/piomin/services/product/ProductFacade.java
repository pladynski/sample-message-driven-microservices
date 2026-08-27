package pl.piomin.services.product;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;

import pl.piomin.services.product.config.ProductConfig;
import pl.piomin.services.product.model.Product;
import pl.piomin.services.product.repository.ProductRepository;

/**
 * Public Graftcode contract for product. Runs in the product process.
 * Bootstraps the original {@link ProductConfig} so {@link ProductRepository}
 * and its seed data live in THIS JVM — not a second copy inside order.
 */
public class ProductFacade {

	private static final Object LOCK = new Object();
	private static volatile ProductRepository repository;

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

	private static ProductRepository repo() {
		if (repository != null) {
			return repository;
		}
		synchronized (LOCK) {
			if (repository == null) {
				try {
					System.out.println("[product pid=" + hostPid()
							+ "] bootstrapping original ProductConfig / ProductRepository in this process");
					Thread.currentThread().setContextClassLoader(ProductConfig.class.getClassLoader());
					SpringApplication app = new SpringApplication(ProductConfig.class);
					app.setWebApplicationType(WebApplicationType.NONE);
					app.setRegisterShutdownHook(false);
					app.setBannerMode(Banner.Mode.OFF);
					ConfigurableApplicationContext ctx = app.run(APP_ARGS);
					repository = ctx.getBean(ProductRepository.class);
					System.out.println("[product pid=" + hostPid()
							+ "] ProductConfig ready, sample=" + repository.findById(1L).getName());
				} catch (Throwable ex) {
					ex.printStackTrace(System.err);
					ProductRepository fallback = new ProductRepository();
					fallback.add(new Product("Test1", 1000, 20));
					fallback.add(new Product("Test2", 1500, 10));
					fallback.add(new Product("Test3", 2000, 20));
					fallback.add(new Product("Test4", 3000, 20));
					fallback.add(new Product("Test5", 1300, 10));
					fallback.add(new Product("Test6", 2700, 10));
					fallback.add(new Product("Test7", 3500, 10));
					fallback.add(new Product("Test8", 1250, 10));
					fallback.add(new Product("Test9", 2450, 10));
					fallback.add(new Product("Test10", 800, 10));
					repository = fallback;
					System.out.println("[product pid=" + hostPid()
							+ "] Spring bootstrap failed, using ProductRepository fallback with ProductConfig seed");
				}
			}
		}
		return repository;
	}

	public static ProductDto findById(long id) {
		System.out.println("[product pid=" + hostPid() + "] findById(" + id + ")");
		Product product = repo().findById(Long.valueOf(id));
		if (product == null) {
			throw new IllegalArgumentException("Product not found: " + id);
		}
		return ProductDto.from(product);
	}

	public static ProductDto[] find(long[] ids) {
		ArrayList<Long> wanted = new ArrayList<Long>();
		for (int i = 0; i < ids.length; i++) {
			wanted.add(Long.valueOf(ids[i]));
		}
		List<Product> found = repo().find(wanted);
		ArrayList<ProductDto> list = new ArrayList<ProductDto>();
		for (Product product : found) {
			list.add(ProductDto.from(product));
		}
		return list.toArray(new ProductDto[0]);
	}

	public static ProductDto update(long id, int count) {
		Product product = repo().findById(Long.valueOf(id));
		product.setCount(count);
		return ProductDto.from(repo().update(product));
	}

	/**
	 * Same logic as {@code ProductService.process}: decrement stock for each id,
	 * reject if any count is 0. Mutates the repository in this process. Returns
	 * {@code ACCEPTED} or {@code REJECTED}.
	 */
	public static String process(long[] productIds) {
		System.out.println("[product pid=" + hostPid() + "] process(ids=" + productIds.length + ")");
		for (int i = 0; i < productIds.length; i++) {
			Product product = repo().findById(Long.valueOf(productIds[i]));
			if (product == null || product.getCount() == 0) {
				return "REJECTED";
			}
			product.setCount(product.getCount() - 1);
			repo().update(product);
		}
		return "ACCEPTED";
	}

}
