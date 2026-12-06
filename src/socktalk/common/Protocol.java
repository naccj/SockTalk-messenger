package socktalk.common;

public class Protocol {
    public static final int PORT = 54321;
    public static final int FILE_PORT = 54322;
    public static final String SEP = "|";

    // ===== 필수구현 =====
    // 클라이언트 -> 서버
    public static final String LOGIN = "LOGIN";							// LOGIN|아이디|비밀번호
    public static final String LOGOUT = "LOGOUT";						// LOGOUT
    public static final String STATUS = "STATUS";						// STATUS|상태
    public static final String LOBBY_NOTICE_SET = "LOBBY_NOTICE_SET";	// LOBBY_NOTICE_SET|내용 (빈 문자열 = 삭제)
    public static final String NOTICE_SET = "NOTICE_SET";				// NOTICE_SET|방ID|내용(빈 문자열 = 삭제)
    public static final String ROOM_CREATE = "ROOM_CREATE";				// ROOM_CREATE|종류|방이름|m|아이디*m
    public static final String ROOM_LEAVE = "ROOM_LEAVE";				// ROOM_LEAVE|방ID
//    public static final String FILE_UPLOAD = "FILE_UPLOAD";				// FILE_UPLOAD|방ID|파일명|크기
//    public static final String FILE_DOWNLOAD = "FILE_DOWNLOAD";			// FILE_DOWNLOAD|파일ID
    
    // 서버 -> 클라이언트
    public static final String LOGIN_OK = "LOGIN_OK";    			// LOGIN_OK|아이디|이름|부서
    public static final String LOGIN_FAIL = "LOGIN_FAIL";			// LOGIN_FAIL|사유
    public static final String USER_LIST = "USER_LIST"; 			// USER_LIST|n|(아이디|이름|부서|상태)xn
    public static final String USER_JOIN = "USER_JOIN";				// USER_JOIN|아이디|이름|부서|상태
    public static final String USER_LEAVE = "USER_LEAVE";			// USER_LEAVE|아이디
    public static final String STATUS_CHANGED = "STATUS_CHANGED";	// STATUS_CHANGED|아이디|상태
    public static final String ROOM_LIST = "ROOM_LIST"; 			// ROOM_LIST|n|(방ID|이름|종류)×n
    public static final String LOBBY_NOTICE = "LOBBY_NOTICE";		// LOBBY_NOTICE|게시자ID|내용
    public static final String NOTICE = "NOTICE"; 					// NOTICE|방ID|게시자ID|내용
    public static final String ROOM_CREATED = "ROOM_CREATED";		// ROOM_CREATED|방ID|이름|종류
    public static final String ROOM_FAIL = "ROOM_FAIL";				// ROOM_FAIL|사유
    public static final String ROOM_MEMBERS = "ROOM_MEMBERS";		// ROOM_MEMBERS|방ID|n|(아이디|이름|상태)*n
//    public static final String FILE_READY = "FILE_READY";			// FILE_READY|토큰
//    public static final String FILE_FAIL = "FILE_FAIL";				// FILE_FAIL|사유
    public static final String FILE_NOTICE = "FILE_NOTICE";			// FILE_NOTICE|방ID|송신자ID|시간|파일ID|파일명|크기


    // 양방향
    public static final String CHAT = "CHAT";	// c->s: CHAT|방ID|내용 / s->c: CHAT|방ID|송신자ID|시간|내용
    
    // ===== 추가시 =====
}