package pl.piomin.services.order.clients;

/** Order-side view of the remote account DTO. */
public class AccountDto {

	public long id;
	public String number;
	public int balance;
	public long customerId;

	public AccountDto() {
	}

	public AccountDto(long id, String number, int balance, long customerId) {
		this.id = id;
		this.number = number;
		this.balance = balance;
		this.customerId = customerId;
	}

}
