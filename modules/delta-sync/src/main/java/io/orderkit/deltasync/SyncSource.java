package io.orderkit.deltasync;

import java.util.List;

public interface SyncSource<T extends Syncable> {

	List<T> findChanged(SyncCursor after, int limitPlusOne);
}
