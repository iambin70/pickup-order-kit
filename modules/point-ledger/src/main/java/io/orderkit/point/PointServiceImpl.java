package io.orderkit.point;

import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class PointServiceImpl implements PointService {

	private static final int MAX_ATTEMPTS = 20;
	private static final int MAX_REFERENCE_KEY_LENGTH = 128;

	private final PointAccountRepository accountRepository;
	private final PointLedgerEntryRepository entryRepository;
	private final TransactionTemplate transactionTemplate;

	@Autowired
	public PointServiceImpl(PointAccountRepository accountRepository,
			PointLedgerEntryRepository entryRepository, PlatformTransactionManager transactionManager) {
		this.accountRepository = accountRepository;
		this.entryRepository = entryRepository;
		this.transactionTemplate = new TransactionTemplate(transactionManager);
		this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	@Override
	public PointResult earn(String ownerRef, long amount, String referenceKey, String memo) {
		return apply(PointEntryType.EARN, ownerRef, amount, referenceKey, memo);
	}

	@Override
	public PointResult spend(String ownerRef, long amount, String referenceKey, String memo) {
		return apply(PointEntryType.SPEND, ownerRef, amount, referenceKey, memo);
	}

	@Override
	public long balanceOf(String ownerRef) {
		if (ownerRef == null || ownerRef.trim().length() == 0) {
			return 0L;
		}
		PointAccount account = accountRepository.findByOwnerRef(ownerRef.trim());
		return account == null ? 0L : account.getBalance();
	}

	@Override
	public List<PointLedgerEntry> history(String ownerRef) {
		if (ownerRef == null || ownerRef.trim().length() == 0) {
			return Collections.emptyList();
		}
		return entryRepository.findByOwnerRefOrderByIdAsc(ownerRef.trim());
	}

	private PointResult apply(final PointEntryType type, String ownerRef, final long amount,
			String referenceKey, final String memo) {
		if (ownerRef == null || ownerRef.trim().length() == 0) {
			throw new IllegalArgumentException("ownerRef must not be empty");
		}
		if (amount <= 0) {
			throw new IllegalArgumentException("amount must be positive");
		}
		if (referenceKey == null || referenceKey.trim().length() == 0) {
			throw new IllegalArgumentException("referenceKey must not be empty");
		}
		final String owner = ownerRef.trim();
		final String key = referenceKey.trim();
		if (key.length() > MAX_REFERENCE_KEY_LENGTH) {
			throw new IllegalArgumentException("referenceKey is too long");
		}
		final String safeMemo = memo == null ? "" : memo;

		for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
			try {
				return transactionTemplate.execute(new TransactionCallback<PointResult>() {
					@Override
					public PointResult doInTransaction(TransactionStatus status) {
						return applyInTransaction(type, owner, amount, key, safeMemo);
					}
				});
			} catch (RuntimeException e) {
				if (isRetryable(e) && attempt < MAX_ATTEMPTS - 1) {
					Thread.yield();
					continue;
				}
				throw e;
			}
		}
		throw new IllegalStateException("unreachable");
	}

	private PointResult applyInTransaction(PointEntryType type, String owner, long amount,
			String key, String memo) {
		PointLedgerEntry existing = entryRepository.findByReferenceKey(key);
		if (existing != null) {
			if (!existing.getOwnerRef().equals(owner) || existing.getType() != type
					|| existing.getAmount() != amount) {
				throw new PointException("IDEMPOTENCY_CONFLICT",
						"referenceKey was already used for a different point entry");
			}
			return new PointResult(owner, existing.getType(), existing.getAmount(),
					existing.getBalanceAfter(), existing.getId(), existing.getReferenceKey(), true);
		}

		long now = System.currentTimeMillis();
		PointAccount account = accountRepository.findByOwnerRef(owner);
		if (account == null) {
			if (type == PointEntryType.SPEND) {
				throw new PointException("INSUFFICIENT_BALANCE", "no point account for " + owner);
			}
			account = new PointAccount(owner, now);
		}
		if (type == PointEntryType.SPEND) {
			if (account.getBalance() < amount) {
				throw new PointException("INSUFFICIENT_BALANCE", "insufficient balance");
			}
			account.subtract(amount, now);
		} else {
			account.add(amount, now);
		}
		accountRepository.save(account);
		PointLedgerEntry entry = entryRepository.save(new PointLedgerEntry(owner, type, amount,
				account.getBalance(), key, memo, now));
		return new PointResult(owner, type, amount, account.getBalance(), entry.getId(), key, false);
	}

	private static boolean isRetryable(RuntimeException e) {
		return e instanceof OptimisticLockingFailureException
				|| e instanceof DataIntegrityViolationException
				|| hasCause(e, javax.persistence.OptimisticLockException.class)
				|| hasCause(e, org.hibernate.StaleObjectStateException.class);
	}

	private static boolean hasCause(Throwable error, Class<?> type) {
		Throwable current = error;
		while (current != null) {
			if (type.isInstance(current)) {
				return true;
			}
			current = current.getCause();
		}
		return false;
	}
}
