package socktalk.server;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;
import java.util.logging.Level;
import java.util.logging.Logger;

/* 
 * 계정파일을 읽어 로그인 검증
 * 파일 형식: 아이디|비밀번호|이름|부서
 */
public class AccountStore {
	private static final Logger logger = Logger.getLogger(AccountStore.class.getName());

	public static class Account {
		public final String id;
		public final String password;
		public final String name;
		public final String dept;

		public Account(String id, String password, String name, String dept) {
			this.id = id;
			this.password = password;
			this.name = name;
			this.dept = dept;
		}
	}

	private Vector<Account> accounts = new Vector<Account>();
	private String path;

	public AccountStore(String path) {
		this.path = path;
		load(path);
	}

	/* 파일이 없거나 형식이 틀려도 로그만 남김 */
	private void load(String path) {
		File file = new File(path);

		if (!file.exists()) {
			logger.severe("계정 파일이 없습니다: " + file.getAbsolutePath());
			return;
		}

		try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"))) {
			String line;
			int lineNo = 0;

			while ((line = br.readLine()) != null) {
				lineNo++;
				// 윈도우 메모장이 UTF-8로 저장하면 맨 앞에 붙는 BOM 제거
				if (lineNo == 1 && line.startsWith("\uFEFF")) {
					line = line.substring(1);
				}

				if (line.trim().isEmpty() || line.startsWith("#")) {
					continue;
				}

				String[] p = line.split("\\|", -1);
				if (p.length != 4 || p[0].trim().isEmpty()) {
					logger.warning(lineNo + "번째 줄 형식 오류, 건너뜀");
					continue;
				}

				accounts.add(new Account(p[0].trim(), p[1], p[2].trim(), p[3].trim()));
			}

			logger.info("계정 " + accounts.size() + "개를 읽었습니다.");
		} catch (IOException e) {
			logger.log(Level.SEVERE, "계정 파일 읽기 오류", e);
		}
	}

	/* 아이디와 비밀번호가 맞으면 계정을, 아니면 null을 반환. */
	public Account login(String id, String password) {
		for (Account a : accounts) {
			if (a.id.equals(id) && a.password.equals(password)) {
				return a;
			}
		}
		return null;
	}
	
	/* 아이디로 계정을 찾음 */
	public Account find(String id) {
		for (Account a : accounts) {
			if (a.id.equals(id)) {
				return a;
			}
		}
		return null;
	}
	
	public List<Account> getAll() {
		return new ArrayList<Account>(accounts);
	}
	
	/* 관리자 : 계정 추가 및 파일에 저장 */
	public synchronized boolean add(String id, String password, String name, String dept) {
		Account a= new Account(id, password, name, dept);
		
		accounts.add(a);
		if(!save()) {
			accounts.remove(a);
			return false;
		}
		return true;
	}
	
	/* 관리자 : 부서 변경 및 파일에 저장 */
	public synchronized boolean changeDept(String id, String dept) {
		for (int i = 0; i < accounts.size(); i++) {
			Account old = accounts.get(i);
			
			if (old.id.equals(id)) {
				accounts.set(i, new Account(old.id, old.password, old.name, dept));
				if (!save()) {
					accounts.set(i, old);
					return false;
				}
				return true;
			}
		}
		return false;
	}
	
	private boolean save() {
		try(
		PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(path), "UTF-8"))) {
			for (Account a : accounts) {
				pw.println(a.id + "|" + a.password + "|" + a.name + "|" + a.dept);
			}
			return !pw.checkError();
			
		} catch (IOException e) {
			// TODO Auto-generated catch block
			logger.log(Level.SEVERE, "계정 파일 저장 오류", e);
			return false;
		}

	}
}
