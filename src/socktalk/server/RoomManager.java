package socktalk.server;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Vector;
import java.util.logging.Logger;

import socktalk.common.Message;
import socktalk.common.Protocol;

/**
 * 채팅방을 관리. 
 * 현재는 부서 단체방만 구현함
 * 접속이 끊겨도 방에 남는다(기존(~11.28) : 접속이 끊기면 방에서 퇴장하도록)
 */
public class RoomManager {
	private static final Logger logger = Logger.getLogger(RoomManager.class.getName());

	public static final String TYPE_DEPT = "DEPT";
	public static final String TYPE_GROUP = "GROUP";
	public static final String TYPE_DM = "DM";
	
	private static final int MAX_HISTORY = 50;	// 방마다 남겨두는 최근 대화 수, 재접속시 보내줌
	
	private static class Room {
		String id;
		String name;
		String type;
		Vector<String> members = new Vector<String>();
		Vector<String[]> history = new Vector<String[]>(); // {송신자ID, 시간, 내용}
		String notice = "";
		String noticeWriter = "";
		String[] pair = null; // 1:1의 두사람
		
		Room(String id, String name, String type) {
			this.id = id;
			this.name = name;
			this.type = type;
		}
	}
	
	private ServerMain server;
	private Vector<Room> rooms = new Vector<Room>();
	private int nextRoomNo = 1; // 방ID에 붙이는 번호(e.g. GROUP_1, DM_2...)
	
	public RoomManager(ServerMain server) {
		this.server = server;
	}
	
	/*
	 * 로그인한 사람을 부서 방에 넣고 ROOM_LIST, CHAT(최근 대화)를 보냄
	 */
	public void joinDeptRoom(ClientHandler handler) {
		synchronized (server) {
			Room room = findRoom(deptRoomID(handler.getDept()));
			
			if (room == null) {
				room = new Room(deptRoomID(handler.getDept()), handler.getDept() + "부서", TYPE_DEPT);
				rooms.add(room);
				logger.info("부서 단체방 생성: " + room.id);
			}
			
			boolean added = false;
			
			if (!room.members.contains(handler.getUserID())) {
				room.members.add(handler.getUserID());
				added = true;
			}
			handler.send(makeRoomList(handler.getUserID()));
			sendAllMembers(handler);
			if (added) {
				sendMembers(room, handler);
			}
			sendNotices(handler);
			sendHistory(handler);
		}
	}
	
	/*
	 * ROOM_CREATE -> 요청자와 초대된 계정을 멤버로 하는 방을 만듦. 
	 * 만들어지면 접속 중인 멤버 쩐체에게 ROOM_CREATED를 보냄
	 * DM은 방이름을 비워두고 이미 두 사람의 방이 있으면 새로 만들지 않음
	 * 방 만들기가 거부되면 요청자에게 ROOM_FAIL을 보내고 만들지 않음
	 */
	public void createRoom(ClientHandler handler, String type, String name, List<String> ids) {
//		logger.info("type=[" + type + "] name=[" + name + "] ids=" + ids);
		String me = handler.getUserID();
		boolean isDm = type.equals(TYPE_DM);
		
		if (!isDm && !type.equals(TYPE_GROUP)) {
			fail(handler, "방 종류가 올바르지 않습니다.");
			return;
		}
		if (!isDm && name.trim().isEmpty()) {
			fail(handler, "그룹 이름을 입력해 주세요.");
			return;
		}
		if (isDm && (ids.size() != 1 || ids.get(0).equals(me))) {
			fail(handler, "대화 상대가 올바르지 않습니다");
			return;
		}
		
		List<String> invited = new ArrayList<String>();
		
		for (String id : ids) {
			if (!id.equals(me) && !invited.contains(id)) {
				invited.add(id);
			}
		}
		if (!isDm && invited.size() < 2) {
			fail(handler, "그룹 방은 3명 이상으로 생성해야 합니다.");
			return;
		}
		for (String id : invited) {
			if (!accountExists(id)) {
				fail(handler, "존재하지 않는 사용자입니다.");
				return;
			}
		}
		
		synchronized (server) {
			if (isDm) {
				Room old = findDm(me, invited.get(0));
				
				if (old != null) {
					if (!old.members.contains(me)) {
						old.members.add(me);
						sendMembers(old);
					}
					handler.send(new Message(Protocol.ROOM_CREATED, old.id, nameFor(old, me), old.type));
					return;
				}
			}
			
			Room room = new Room(type + "_" + nextRoomNo++, isDm ? "" : name.trim(), type);
			
			if (isDm) {
				room.pair = new String[] {me, invited.get(0)};
			}
			room.members.add(me);
			room.members.addAll(invited);
			rooms.add(room);
			
			
			for (String id : room.members) {
				ClientHandler c = server.findUser(id);
				
				if (c != null) {
					c.send(new Message(Protocol.ROOM_CREATED, room.id, nameFor(room, id), room.type));
				}
			}
			sendMembers(room);
			logger.info("방을 만들었습니다: " + room.id + ", 멤버 " + room.members.size() + "명, 요청자 " + me);
		}
	}
	
	/* 보여줄 방 이름 (1:1은 상대아이디가 방 이름) */
	private String nameFor(Room r, String userID) {
		if(r.pair == null) {
			return r.name;
		}
		return r.pair[0].equals(userID) ? r.pair[1] : r.pair[0];
	}
	
	private void fail(ClientHandler handler, String reason) {
		logger.warning("방 만들기가 거부되었습니다: " + handler.getUserID() + ", " + reason);
		handler.send(new Message(Protocol.ROOM_FAIL, reason));
	}
	
	private boolean accountExists(String id) {
		for (AccountStore.Account a : server.getAccounts().getAll()) {
			if(a.id.equals(id)) {
				return true;
			}
		}
		return false;
	}
	
	/*
	 * ROOM_LEAVE|방ID
	 * */
	public boolean leave(ClientHandler handler, String roomID) {
		synchronized (server) {
			Room room = findRoom(roomID);
			
			if (room == null || room.type.equals(TYPE_DEPT) || !room.members.contains(handler.getUserID())) {
				return false;
			}
			
			room.members.remove(handler.getUserID());
			handler.send(makeRoomList(handler.getUserID()));
			
			if (room.members.isEmpty()) {
				rooms.remove(room);
			}
			else {
				sendMembers(room);
			}
		}
		logger.info("방에서 나갔습니다: " + roomID + ", " + handler.getUserID());
		return true;
	}
	
	/* ROOM_MEMBERS|방ID|n|(아이디|이름|상태)*n */
	private Message makeMembers(Room room) {
		List<String> fields = new ArrayList<String>();
		
		fields.add(room.id);
		fields.add(String.valueOf(room.members.size()));
		for (String id : room.members) {
			AccountStore.Account a = server.getAccounts().find(id);
			ClientHandler c = server.findUser(id);
			
			fields.add(id);
			fields.add(a == null ? id : a.name);
			fields.add(c == null ? ClientHandler.STATUS_OFFLINE : c.getStatus());
		}
		return new Message(Protocol.ROOM_MEMBERS, fields.toArray(new String[0]));
	}
	
	/* 방의 접속 중인 멤버 전체에게 참여자 목록을 보냄 */
	private void sendMembers(Room room, ClientHandler except) {
		Message msg = makeMembers(room);
		
		for (String id : room.members) {
			ClientHandler c = server.findUser(id);
			
			if (c != null && c!= except) {
				c.send(msg);
			}
		}
	}
	
	private void sendMembers(Room room) {
		sendMembers(room, null);
	}
	
	/* 로그인한 사람이 멤버인 모든 방의 참여자 목록을 보냄 */
	private void sendAllMembers(ClientHandler handler) {
		for (Room r : rooms) {
			if (r.members.contains(handler.getUserID())) {
				handler.send(makeMembers(r));
			}
		}
	}
	
	/* 두 사람이 멤버인 DM방을 찾음 없으면 null */
	private Room findDm(String a, String b) {
		for (Room r : rooms) {
			if (r.pair != null && Arrays.asList(r.pair).contains(a) && Arrays.asList(r.pair).contains(b)) {
				return r;
			}
		}
		return null;
	}

	/*
	 * CHAT|방ID|내용 -> 방 멤버 전체에게 CHAT|방ID|송신자ID|시간|내용
	 * 오프라인인인 멤버는 건너뛰고 다음에 접속시 기록으로 받음
	 * 내용이 비었거나 방이 없거나 그 방의 멤버가 아닌 경우 false 반환 
	 */
	public boolean chat(ClientHandler handler, String roomID, String text) {
		if (text.trim().isEmpty()) {
			return false;
		}
		synchronized (server) {
			Room room = findRoom(roomID);
			
			if(room == null || !room.members.contains(handler.getUserID())) {
				return false;
			}
			
			String time = new SimpleDateFormat("HH:mm").format(new Date());
			
			room.history.add(new String[] { handler.getUserID(), time, text });
			if (room.history.size() > MAX_HISTORY) {
				room.history.remove(0);
			}
			
			Message msg = new Message(Protocol.CHAT, room.id, handler.getUserID(), time, text);
			
			for (String id : room.members) {
				ClientHandler c = server.findUser(id);
				
				if (c != null) {
					c.send(msg);					
				}
			}
		}
		return true;
	}
	
	/* 부서 변경시 이전 부서 방의 멤버에서 제거 */
	public void leaveDeptRoom(String userID, String dept) {
		synchronized (server) {
			Room room = findRoom(deptRoomID(dept));
			
			if (room != null && room.members.remove(userID)) {
				sendMembers(room);
			}
		}
	}
	
	public boolean isMember(String roomID, String userID) {
		synchronized (server) {
			Room room = findRoom(roomID);
			
			return room != null && room.members.contains(userID);
		}
	}
	
	public boolean addFile(String roomID, String userID, String fileID, String name, long size) {
		synchronized (server) {
			Room room = findRoom(roomID);
			
			if (room == null || !room.members.contains(userID)) {
				return false;
			}
			
			String time = new SimpleDateFormat("HH:mm").format(new Date());
			
			room.history.add(new String[] { userID, time, fileID, name, String.valueOf(size) });
			if (room.history.size() > MAX_HISTORY) {
				room.history.remove(0);
			}
			
			Message msg = new Message(Protocol.FILE_NOTICE, room.id, userID, time, fileID, name, String.valueOf(size));
			
			for (String id : room.members) {
				ClientHandler c = server.findUser(id);
				
				if (c != null) {
					c.send(msg);
				}
			}
		}
		return true;
	}
	
	/*
	 * NOTICE_SET|방ID|내용 -> 작성자 포함 같은 방 멤버에게 NOTICE|방ID|게시자ID|내용 
	 * 내용이 비었거나 공백일 경우 삭제
	 */
	public boolean setNotice(ClientHandler handler, String roomID, String text) {
		boolean isDelete = text.trim().isEmpty();
		
		synchronized (server) {
			Room room = findRoom(roomID);
			
			if (room == null || !room.members.contains(handler.getUserID())) {
				return false;
			}
			
			if (isDelete) {
				room.notice = "";
				room.noticeWriter = "";
			}
			else {
				room.notice = text;
				room.noticeWriter = handler.getUserID();
			}
			
			Message msg = new Message(Protocol.NOTICE, room.id, handler.getUserID(), room.notice);
			
			for (String id : room.members) {
				ClientHandler c = server.findUser(id);
				
				if (c != null) {
					c.send(msg);
				}
			}
		}
		logger.info("방 공지 " + (isDelete ? "삭제" : "등록") + ": " + roomID + ", " + handler.getUserID());
		return true;
	}
	
	/* 속한 방에 현재 공지를 보냄 없는방은 건너뜀 */
	private void sendNotices(ClientHandler handler) {
		for (Room r : rooms) {
			if (r.members.contains(handler.getUserID()) && !r.notice.isEmpty()) {
				handler.send(new Message(Protocol.NOTICE, r.id, r.noticeWriter, r.notice));
			}
		}
		
	}
	
	/* 외부도움
	 * 멤버인 방의 지난 대화를 CHAT 형식 그대로 오래된 것부터 보냄 */
	private void sendHistory(ClientHandler handler) {
		for (Room r : rooms) {
			if (!r.members.contains(handler.getUserID())) {
				continue;
			}
			for (String[] h : r.history) {
				if (h.length == 5) {
					handler.send(new Message(Protocol.FILE_NOTICE, r.id, h[0], h[1], h[2], h[3], h[4]));
				}
				else {
					handler.send(new Message(Protocol.CHAT, r.id, h[0], h[1], h[2]));
				}
			}
		}
		
	}
	
	/* ROOM_LIST|n|(방ID|이름|종류)×n. 이 사람이 멤버인 방만 담는다. */
	private Message makeRoomList(String userID) {
		List<String> fields =  new ArrayList<String>();
		int count = 0;
		
		for (Room r : rooms) {
			if (r.members.contains(userID)) {
				fields.add(r.id);
				fields.add(nameFor(r, userID));
				fields.add(r.type);
				count++;
			}
		}
		
		fields.add(0, String.valueOf(count));
		return new Message(Protocol.ROOM_LIST, fields.toArray(new String[0]));
	}
	
	private Room findRoom(String roomID) {
		for (Room r : rooms) {
			if (r.id.equals(roomID)) {
				return r;
			}
		}
		return null;
	}
	
	private String deptRoomID(String dept) {
		return "DEPT_" + dept;
	}

}
