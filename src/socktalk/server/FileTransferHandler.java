package socktalk.server;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Hashtable;
import java.util.logging.Level;
import java.util.logging.Logger;

import socktalk.common.Protocol;

/**
 * 파일 전송
 */

public class FileTransferHandler implements Runnable {
	private static final Logger logger = Logger.getLogger(FileTransferHandler.class.getName());
	
	private static final String UPLOAD_DIR = "uploads"; 
	private static final String MODE_UPLOAD = "UPLOAD";
	private static final String MODE_DOWNLOAD = "DOWNLOAD";
	
	private static class FileInfo {
		String roomID;
		String name;
		long size;
	}
	
	private ServerMain server;
	private Hashtable<String, FileInfo> files = new Hashtable<String, FileInfo>();
	private int nextFileNo = 1;
	
	public FileTransferHandler(ServerMain server) {
		this.server = server;
	}
	
	@Override
	public void run() {
		new File(UPLOAD_DIR).mkdirs();
		
		try (ServerSocket serverSocket = new ServerSocket(Protocol.FILE_PORT)) {
			logger.info("파일 서버가 시작되었습니다. 포트: " + Protocol.FILE_PORT);
			
			while (true) {
				Socket socket = serverSocket.accept();
				
				new Session(socket).start();
			}
		} catch (IOException e) {
			logger.log(Level.SEVERE, "파일 서버 소켓 오류", e);
		}
	}
	
	private String cleanName(String name) {
		String n = name.replace('\\', '/');
		n = n.substring(n.lastIndexOf('/') + 1);
		
		StringBuilder sb = new StringBuilder();
		
		for (char c : n.toCharArray()) {
			if (c >= 32) {
				sb.append(c);
			}
		}
		n = sb.toString().trim();
		if (n.equals(".") || n.equals("..")) {
			return "";
		}
		return n;
	}
	
	private synchronized String newFileID() {
		return "F" + nextFileNo++;
	}
	
	private boolean isOnline(String userID) {
		synchronized (server) {
			return server.findUser(userID) != null;
		}
	}
	
	private class Session extends Thread {
		private Socket socket;
		
		Session(Socket socket) {
			this.socket = socket;
		}
		
		@Override
		public void run() {
			try {
				DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
				DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
				String mode = in.readUTF();
				
				if (mode.equals(MODE_UPLOAD)) {
					receive(in, out);
				}
				else if (mode.equals(MODE_DOWNLOAD)) {
					sendFile(in, out);
				}
				else {
					logger.warning("알수없는 파일 소켓 요청을 닫았습니다: " + socket.getInetAddress());
				}
			} catch (IOException e) {
				logger.info("파일 소켓 요청이 끊어졌습니다: " + socket.getInetAddress());
			} finally {
				try {
					socket.close();
				} catch (IOException e) {
					logger.log(Level.WARNING, "파일 소켓 닫기 오류", e);
				}
			}			
		}
		
		private void fail(DataOutputStream out, String userID, String reason) throws IOException {
			logger.warning("파일 요청이 거부되었습니다: " + userID + ", " + reason);
			out.writeUTF("FAIL|" + reason);
			out.flush();
		}
		
		private void receive(DataInputStream in, DataOutputStream out) throws IOException {
			String userID = in.readUTF();
			String roomID = in.readUTF();
			String name = cleanName(in.readUTF());
			long size = in.readLong();
			
			if (!isOnline(userID)) {
				fail(out, userID, "로그인한 사용자가 아닙니다.");
				return;
			}
			if (size <= 0) {
				fail(out, userID, "빈 파일은 보낼 수 없습니다.");
				return;
			}
			if (name.isEmpty()) {
				fail(out, userID, "파일 이름이 올바르지 않습니다.");
				return;
			}
			if (!server.getRoomManager().isMember(roomID, userID)) {
				fail(out, userID, "채팅방 참여자가 아닙니다.");
				return;
			}
			
			out.writeUTF("READY");
			out.flush();
			
			String fileID = newFileID();
			File tmp = new File(UPLOAD_DIR, fileID + ".tmp");
			File dest = new File(UPLOAD_DIR, fileID);
			
			try (FileOutputStream fos = new FileOutputStream(tmp)) {
				byte[] buf = new byte[8192];
				long remain = size;
				
				while (remain > 0) {
					int n = in.read(buf, 0, (int) Math.min(buf.length, remain));
					
					if (n < 0) {
						throw new IOException("파일이 다 오기 전에 연결이 끊어졌습니다.");
					}
					fos.write(buf, 0, n);
					remain -= n;
				}
			} catch (IOException e) {
				tmp.delete();
				logger.warning("파일 전송이 중단되었습니다: " + userID + ", " + e.getMessage());
				return;
			}
			
			if (!tmp.renameTo(dest)) {
				tmp.delete();
				fail(out, userID, "파일을 저장하지 못했습니다.");
				return;
			}
			
			FileInfo info = new FileInfo();
			
			info.roomID = roomID;
			info.name = name;
			info.size = size;
			files.put(fileID, info);
			
			if (!server.getRoomManager().addFile(roomID, userID, fileID, name, size)) {
				files.remove(fileID);
				dest.delete();
				fail(out, userID, "채팅방 참여자가 아닙니다.");
				return;
			}
			
			out.writeUTF("OK");
			out.flush();
			logger.info("파일을 받았습니다: " + fileID + ", " + name + ", " + size + "바이트, " + userID);
		}
		
		private void sendFile(DataInputStream in, DataOutputStream out) throws IOException {
			String userID = in.readUTF();
			String fileID = in.readUTF();
			FileInfo info = files.get(fileID);
			
			if (!isOnline(userID)) {
				fail(out, userID, "로그인한 사용자가 아닙니다.");
				return;
			}
			if (info == null) {
				fail(out, userID, "존재하지 않는 파일입니다.");
				return;
			}
			if (!server.getRoomManager().isMember(info.roomID, userID)) {
				fail(out, userID, "채팅방 참여자가 아닙니다.");
				return;
			}
			
			File f = new File(UPLOAD_DIR, fileID);
			
			if (!f.isFile()) {
				fail(out, userID, "파일을 찾을 수 없습니다.");
				return;
			}
			
			out.writeUTF("OK");
			out.writeLong(f.length());
			try (FileInputStream fis = new FileInputStream(f)) {
				byte[] buf = new byte[8192];
				int n;
				
				while ((n = fis.read(buf)) > 0) {
					out.write(buf, 0, n);
				}
 			}
			out.flush();
			logger.info("파일을 보냈습니다: " + fileID + ", " + userID);
		}
	}
}
