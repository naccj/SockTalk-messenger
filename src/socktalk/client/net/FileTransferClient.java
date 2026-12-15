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

// 별도 파일 전송 포트로 소켓을 따로 열어 파일을 업로드, 다운로드 하는 유틸리티
public class FileTransferClient {
	private static final int CONNECT_TIMEOUT_MS = 3000;
	private static final int BUFFER_SIZE = 8192;
	
	// 업로드: UPLOAD -> userId -> roomId -> fileName -> size -> (READY) -> 파일 바이트 -> (OK)
	public static void upload(String serverAddress, String userId, String roomId, File file) throws IOException {
		// 외부 도움(AI): 통신 클래스에서 UI 팝업을 직접 띄우지 않고 throw new IOException으로 ChatFrame에 오류 전달
		if (file == null || !file.isFile()) {
			throw new IOException("전송할 파일을 찾을 수 없습니다.");
		}
		if (file.length() <= 0) {
			throw new IOException("빈 파일은 보낼 수 없습니다.");
		}
		
		// 외부 도움(공식문서): try-with-resources(try 소괄호)로 블록 종료 시 소켓, 스트림 자동 close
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
				throw new IOException(getFailReason(ready, "파일 업로드가 거부되었습니다."));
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
				throw new IOException(getFailReason(done, "파일 저장에 실패했습니다."));
			}
		}
	}
	
	// 다운로드: DOWNLOAD -> userId -> fileId -> (OK) -> size -> 파일 바이트
	// 외부 도움(공식문서): try-with-resources로 블록 종료 시 소켓, 스트림 자동 close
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
				throw new IOException(getFailReason(resp, "파일 다운로드가 거부되었습니다."));
			}
			
			long remain = in.readLong();
			try (BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(destFile))){
				byte[] buf = new byte[BUFFER_SIZE];
				// 헤더에서 받은 파일 크기(remain)만큼만 읽어 수신 끝 경계를 보장
				while (remain > 0) {
					int nRead = in.read(buf, 0, (int)Math.min(buf.length, remain));
					if (nRead < 0) {
						throw new IOException("파일을 받는 중 연결이 끊어졌습니다.");
					}
					bos.write(buf, 0, nRead);
					remain -= nRead;
				}
			}catch (IOException e) {
				// 전송 중단으로 깨진 파일이 남지 않도록 삭제
				destFile.delete();
				throw e;
			}
		}
	}
	
	// 서버의 "FAIL|사유" 응답에서 사용자에게 보여줄 사유 문자열만 추출
	private static String getFailReason(String resp, String defaultMsg) {
		if (resp != null && resp.startsWith("FAIL|") && resp.length() > 5) {
			// resp에서 인덱스 5번부터("FAIL|" 제외)의 사유 문자열만 꺼내오기
			return resp.substring(5);
		}
		return defaultMsg;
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