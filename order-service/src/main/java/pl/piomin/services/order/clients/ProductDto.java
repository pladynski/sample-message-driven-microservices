package pl.piomin.services.order.clients;

/** Order-side view of the remote product DTO. */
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

}
