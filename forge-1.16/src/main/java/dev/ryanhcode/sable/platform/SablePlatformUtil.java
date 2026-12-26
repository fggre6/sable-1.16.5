package dev.ryanhcode.sable.platform;

import java.util.ServiceLoader;

public class SablePlatformUtil {
	public static <T> T load(Class<T> clazz) {
		java.util.Iterator<T> it = ServiceLoader.load(clazz, SablePlatformUtil.class.getClassLoader()).iterator();
		if (!it.hasNext()) {
			throw new NullPointerException("Failed to load service for " + clazz.getName());
		}
		return it.next();
	}
}