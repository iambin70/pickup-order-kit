package io.orderkit.idempotency;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;

import javax.servlet.ServletOutputStream;
import javax.servlet.WriteListener;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpServletResponseWrapper;

class CachedResponseWrapper extends HttpServletResponseWrapper {

	private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
	private PrintWriter writer;
	private ServletOutputStream outputStream;

	CachedResponseWrapper(HttpServletResponse response) {
		super(response);
	}

	@Override
	public ServletOutputStream getOutputStream() throws IOException {
		if (writer != null) {
			throw new IllegalStateException("getWriter() has already been called");
		}
		if (outputStream == null) {
			outputStream = new ServletOutputStream() {
				@Override
				public void write(int b) {
					buffer.write(b);
				}

				@Override
				public void write(byte[] b, int off, int len) {
					buffer.write(b, off, len);
				}

				@Override
				public boolean isReady() {
					return true;
				}

				@Override
				public void setWriteListener(WriteListener writeListener) {
					throw new UnsupportedOperationException("async write is not supported");
				}
			};
		}
		return outputStream;
	}

	@Override
	public PrintWriter getWriter() throws IOException {
		if (outputStream != null) {
			throw new IllegalStateException("getOutputStream() has already been called");
		}
		if (writer == null) {
			String encoding = getCharacterEncoding();
			if (encoding == null || encoding.trim().length() == 0) {
				encoding = "UTF-8";
			}
			writer = new PrintWriter(new OutputStreamWriter(buffer, encoding));
		}
		return writer;
	}

	byte[] getCapturedBody() {
		if (writer != null) {
			writer.flush();
		}
		return buffer.toByteArray();
	}
}
