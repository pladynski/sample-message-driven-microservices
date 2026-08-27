package pl.piomin.services.account;

import pl.piomin.services.account.model.Account;

/** Portable Graftcode DTO for account (primitives + String only). */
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

	public static AccountDto from(Account account) {
		return new AccountDto(account.getId(), account.getNumber(), account.getBalance(),
				account.getCustomerId());
	}

}
