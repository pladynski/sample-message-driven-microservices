package pl.piomin.services.product;

import pl.piomin.services.product.model.Product;

/** Portable Graftcode DTO for product (primitives + String only). */
public class ProductDto {

	public long id;
	public String name;
	public int price;
	public int count;

	public ProductDto() {
	}

	public ProductDto(long id, String name, int price, int count) {
		this.id = id;
		this.name = name;
		this.price = price;
		this.count = count;
	}

	public static ProductDto from(Product product) {
		return new ProductDto(product.getId(), product.getName(), product.getPrice(), product.getCount());
	}

}
