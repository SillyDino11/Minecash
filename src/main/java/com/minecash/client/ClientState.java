package com.minecash.client;

import com.minecash.Payloads;

import java.util.List;

/** What the client currently knows from the server. */
public final class ClientState {
	/** -1 = not received yet. */
	public static long balance = -1;
	public static List<Payloads.Entry> catalog = List.of();

	public static boolean statusOk;
	public static String statusText = "";
	public static long statusAt;

	private ClientState() {}

	public static void setStatus(boolean ok, String text) {
		statusOk = ok;
		statusText = text;
		statusAt = System.currentTimeMillis();
	}

	public static void reset() {
		balance = -1;
		catalog = List.of();
		statusText = "";
	}
}
