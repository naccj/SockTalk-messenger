package socktalk.client.net;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;

import socktalk.common.Protocol;

public class FileTransferClient {
	private static final int CONNECT_TIMEOUT_MS = 3000;
	private static final int BUFFER_SIZE = 8192;
	
	// 업로드: UPLOAD -> userId -> roomId -> fileName -> size -> (READY) -> 파일 바이트 -> (OK)
	public static void upload(String serverAddress, String userId, String roomId, File file) throws IOException {
		if (file == null || !file.isFile()) {
			throw new IOException("전송할 파일을 찾을 수 없습니다.");
		}
		if (file.length() <= 0) {
			throw new IOException("빈 파일은 보낼 수 없습니다.");
		}
		
		try (Socket socket = new Socket()) {
			socket.connect(new InetSocketAddress(serverAddress, Protocol.FILE_PORT), CONNECT_TIMEOUT_MS);
			
			DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
			DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
			
			out.writeUTF("UPLOAD");
			out.writeUTF(userId);
			out.writeUTF(roomId);
			out.writeUTF(file.getName());
			out.writeLong(file.length());
			out.flush();
			
			String ready = in.readUTF();
			if (!"READY".equals(ready)) {
				throw new IOException(extractFailReason(ready, "파일 업로드가 거부되었습니다."));
			}
			
			try (BufferedInputStream bis = new BufferedInputStream(new FileInputStream(file))) {
				byte[] buf = new byte[BUFFER_SIZE];
				int nRead;
				while ((nRead = bis.read(buf)) != -1) {
					out.write(buf, 0, nRead);
				}
			}
			out.flush();
			
			String done = in.readUTF();
			if (!"OK".equals(done)) {
				throw new IOException(extractFailReason(done, "파일 저장에 실패했습니다."));
			}
		}
	}
	
	// 다운로드: DOWNLOAD -> userId -> fileId -> (OK) -> size -> 파일 바이트
	public static void download(String serverAddress, String userId, String fileId, File destFile) throws IOException{
		try (Socket socket = new Socket()){
			socket.connect(new InetSocketAddress(serverAddress, Protocol.FILE_PORT), CONNECT_TIMEOUT_MS);
			
			DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
			DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
			
			out.writeUTF("DOWNLOAD");
			out.writeUTF(userId);
			out.writeUTF(fileId);
			out.flush();
			
			String resp = in.readUTF();
			if (!"OK".equals(resp)) {
				throw new IOException(extractFailReason(resp, "파일 다운로드가 거부되었습니다."));
			}
			
			long remain = in.readLong();
			try (BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(destFile))){
				byte[] buf = new byte[BUFFER_SIZE];
				while (remain > 0) {
					int nRead = in.read(buf, 0, (int)Math.min(buf.length, remain));
					if (nRead < 0) {
						throw new IOException("파일을 받는 중 연결이 끊어졌습니다.");
					}
					bos.write(buf, 0, nRead);
					remain -= nRead;
				}
			}catch (IOException e) {
				destFile.delete();
				throw e;
			}
		}
	}
	
	private static String extractFailReason(String resp, String fallback) {
		if (resp != null && resp.startsWith("FAIL|") && resp.length() > 5) {
			return resp.substring(5);
		}
		return fallback;
	}
	
	// 화면 표시용 파일 크기 포맷
	public static String formatSize(long bytes) {
		if (bytes < 1024) {
			return bytes + " B";
		}
		if (bytes < 1024 * 1024) {
			return String.format("%.1f KB", bytes / 1024.0);
		}
		return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
	}
}