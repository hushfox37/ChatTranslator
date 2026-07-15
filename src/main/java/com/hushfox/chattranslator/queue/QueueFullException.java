package com.hushfox.chattranslator.queue;

public final class QueueFullException extends RuntimeException {
	public QueueFullException() {
		super("Translation queue is full");
	}
}
