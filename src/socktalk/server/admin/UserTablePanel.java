package socktalk.server.admin;

import java.awt.BorderLayout;
import java.util.Vector;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/**
 * 외부도움
 * 관리자 화면의 사용자 표
 */
public class UserTablePanel extends JPanel {
	private DefaultTableModel tableModel;
	private JTable t_users;
	private Runnable onSelect;

	public UserTablePanel() {
		setLayout(new BorderLayout());
		setBorder(BorderFactory.createTitledBorder("사용자 목록"));
		
		tableModel = new DefaultTableModel(new String[] {"아이디", "이름", "부서"}, 0) {
			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		
		t_users= new JTable(tableModel);
		t_users.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		t_users.getSelectionModel().addListSelectionListener(e -> {
			if (!e.getValueIsAdjusting() && onSelect != null) {
				onSelect.run();
			}
		});
		
		JScrollPane sp = new JScrollPane(t_users);
		
		add(sp, BorderLayout.CENTER);
	}
	
	public void setOnSelect(Runnable onSelect) {
		this.onSelect = onSelect;
	}
	
	public void loadUsers(Vector<String[]> users) {
		String[] sel = getSelectedUser();
		String selID = sel == null ? null : sel[0];
		
		tableModel.setRowCount(0);
		for (String[] u : users) {
			tableModel.addRow(u);
		}
		if (selID != null) {
			for (int i = 0; i < tableModel.getRowCount(); i++) {
				if (selID.equals(tableModel.getValueAt(i, 0))) {
					t_users.setRowSelectionInterval(i, i);
					break;
				}
			}
		}
	}
	
	public String[] getSelectedUser() {
		int row = t_users.getSelectedRow();
		
		if (row < 0) {
			return null;
		}
		
		String[] u = new String[3];
		
		for (int i = 0; i < 3; i++) {
			u[i] = (String) tableModel.getValueAt(row, i);
		}
		
		return u;
	}
	
	public Vector<String> getDepts() {
		Vector<String> depts = new Vector<String>();
		
		for (int i = 0; i < tableModel.getRowCount(); i++) {
			String d = (String) tableModel.getValueAt(i, 2);
			
			if (!depts.contains(d)) {
				depts.add(d);
			}
		}
		
		return depts;
	}
}
