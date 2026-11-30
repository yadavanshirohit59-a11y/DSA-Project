import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.Scanner;

/**
 * Contact Manager with Fast Search (console)
 * Concepts: BST, Hashing, Sorting, Linked List, File Handling
 *
 * Linked list : stores all contacts (in the order they were added)
 * BST         : index of contacts by name (name-ordered browsing, search by name)
 * HashMap     : index of contacts by phone number (fast phone lookup, unique phone check)
 *
 * contacts.txt : id|name|phone|email   (email can be empty)
 */
public class Main {

    // ---------- helper classes ----------

    /** One contact. It is also one node of the linked list. */
    static class Contact {
        private final int idNo;
        private String name;
        private String phone;
        private String email;
        private Contact next;

        Contact(int idNo, String name, String phone, String email) {
            this.idNo = idNo;
            this.name = name;
            this.phone = phone;
            this.email = email;
        }

        int getIdNo()        { return idNo; }
        String getId()       { return "C" + idNo; }
        String getName()     { return name; }
        String getPhone()    { return phone; }
        String getEmail()    { return email; }
        Contact getNext()    { return next; }
        void setNext(Contact c) { next = c; }
        void setDetails(String n, String p, String e) { name = n; phone = p; email = e; }
    }

    /** One node of the binary search tree (ordered by name). */
    static class BSTNode {
        private final Contact contact;
        private BSTNode left;
        private BSTNode right;

        BSTNode(Contact contact) { this.contact = contact; }

        Contact getContact() { return contact; }
        BSTNode getLeft()    { return left; }
        BSTNode getRight()   { return right; }
        void setLeft(BSTNode n)  { left = n; }
        void setRight(BSTNode n) { right = n; }
    }

    // ---------- data ----------

    static final String FILE_NAME = "contacts.txt";

    static Contact head = null;                                  // linked list of contacts
    static Contact tail = null;
    static BSTNode root = null;                                  // BST by name
    static HashMap<String, Contact> phoneIndex = new HashMap<>(); // phone -> contact
    static int nextId = 101;
    static int count = 0;

    static Scanner sc = new Scanner(System.in);

    // ---------- validation ----------

    static boolean isValidPhone(String p) {
        return p.matches("\\d{10}");                             // exactly 10 digits
    }

    static boolean isValidEmail(String e) {
        return e.isEmpty() || e.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    }

    static String format(Contact c) {
        String s = c.getId() + " | " + c.getName() + " | " + c.getPhone();
        if (!c.getEmail().isEmpty()) s += " | " + c.getEmail();
        return s;
    }

    // ---------- BST (ordered by name, then by id) ----------

    static int compare(Contact a, Contact b) {
        int r = a.getName().compareToIgnoreCase(b.getName());
        if (r != 0) return r;
        return Integer.compare(a.getIdNo(), b.getIdNo());
    }

    static BSTNode bstInsert(BSTNode node, Contact c) {
        if (node == null) return new BSTNode(c);
        if (compare(c, node.getContact()) < 0) node.setLeft(bstInsert(node.getLeft(), c));
        else node.setRight(bstInsert(node.getRight(), c));
        return node;
    }

    static BSTNode bstDelete(BSTNode node, Contact c) {
        if (node == null) return null;
        int r = compare(c, node.getContact());
        if (r < 0) {
            node.setLeft(bstDelete(node.getLeft(), c));
        } else if (r > 0) {
            node.setRight(bstDelete(node.getRight(), c));
        } else {
            if (node.getLeft() == null) return node.getRight();
            if (node.getRight() == null) return node.getLeft();
            BSTNode m = node.getRight();                         // smallest node on the right
            while (m.getLeft() != null) m = m.getLeft();
            BSTNode copy = new BSTNode(m.getContact());          // put it in place of this node
            copy.setLeft(node.getLeft());
            copy.setRight(bstDelete(node.getRight(), m.getContact()));
            return copy;
        }
        return node;
    }

    /** Prints all contacts in name order (in-order traversal). */
    static void inOrder(BSTNode node) {
        if (node == null) return;
        inOrder(node.getLeft());
        System.out.println(format(node.getContact()));
        inOrder(node.getRight());
    }

    /** Finds every contact with this name (ignoring letter case). Returns how many were found. */
    static int searchName(BSTNode node, String name) {
        if (node == null) return 0;
        int r = name.compareToIgnoreCase(node.getContact().getName());
        if (r < 0) return searchName(node.getLeft(), name);
        if (r > 0) return searchName(node.getRight(), name);
        int found = 1;
        System.out.println(format(node.getContact()));
        found += searchName(node.getLeft(), name);
        found += searchName(node.getRight(), name);
        return found;
    }

    // ---------- linked list ----------

    static void listAdd(Contact c) {
        c.setNext(null);
        if (head == null) { head = c; tail = c; }
        else { tail.setNext(c); tail = c; }
    }

    static void listRemove(Contact c) {
        Contact prev = null, cur = head;
        while (cur != null && cur != c) { prev = cur; cur = cur.getNext(); }
        if (cur == null) return;
        if (prev == null) head = cur.getNext(); else prev.setNext(cur.getNext());
        if (cur == tail) tail = prev;
    }

    // ---------- keep the three structures together ----------

    static void addToAll(Contact c) {
        listAdd(c);
        root = bstInsert(root, c);
        phoneIndex.put(c.getPhone(), c);
        count++;
    }

    static void removeFromAll(Contact c) {
        listRemove(c);
        root = bstDelete(root, c);
        phoneIndex.remove(c.getPhone());
        count--;
    }

    // ---------- file handling ----------

    static void loadContacts() {
        File f = new File(FILE_NAME);
        if (!f.exists()) return;                                 // first run: no contacts yet
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] p = line.split("\\|", -1);
                if (p.length < 3 || !p[0].startsWith("C")) continue;
                try {
                    int idNo = Integer.parseInt(p[0].substring(1));
                    String phone = p[2].trim();
                    String email = p.length > 3 ? p[3].trim() : "";
                    if (!isValidPhone(phone) || phoneIndex.containsKey(phone)) continue;
                    addToAll(new Contact(idNo, p[1].trim(), phone, email));
                    if (idNo >= nextId) nextId = idNo + 1;
                } catch (NumberFormatException e) {
                    // ignore a wrong line
                }
            }
        } catch (IOException e) {
            System.out.println("Could not read " + FILE_NAME + ": " + e.getMessage());
        }
    }

    static void saveContacts() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(FILE_NAME))) {
            for (Contact c = head; c != null; c = c.getNext()) {
                pw.println(c.getId() + "|" + c.getName() + "|" + c.getPhone() + "|" + c.getEmail());
            }
        } catch (IOException e) {
            System.out.println("Could not save " + FILE_NAME + ": " + e.getMessage());
        }
    }

    // ---------- features ----------

    static String ask(String prompt) {
        System.out.print(prompt);
        return sc.hasNextLine() ? sc.nextLine().trim() : null;
    }

    static void addContact() {
        String name = ask("Enter name: ");
        if (name == null) return;
        if (name.isEmpty()) { System.out.println("Name cannot be empty."); return; }
        String phone = ask("Enter phone (10 digits): ");
        if (phone == null) return;
        if (!isValidPhone(phone)) {
            System.out.println("Invalid phone number. Enter exactly 10 digits.");
            return;
        }
        if (phoneIndex.containsKey(phone)) {
            System.out.println("Phone number already exists.");
            return;
        }
        String email = ask("Enter email (press Enter to skip): ");
        if (email == null) email = "";
        if (!isValidEmail(email)) { System.out.println("Invalid email address."); return; }

        Contact c = new Contact(nextId++, name, phone, email);
        addToAll(c);
        System.out.println("Contact added: " + format(c));
    }

    static void displayContacts() {
        if (root == null) { System.out.println("No contacts found."); return; }
        System.out.println("----- Contacts (name order) -----");
        inOrder(root);
    }

    static void searchContact() {
        String how = ask("Search by 1. Name  2. Phone: ");
        if (how == null) return;
        if (how.equals("1")) {
            String name = ask("Enter name: ");
            if (name == null) return;
            if (searchName(root, name) == 0) System.out.println("Contact not found.");
        } else if (how.equals("2")) {
            String phone = ask("Enter phone: ");
            if (phone == null) return;
            Contact c = phoneIndex.get(phone);                   // HashMap lookup
            if (c == null) System.out.println("Contact not found.");
            else System.out.println(format(c));
        } else {
            System.out.println("Invalid choice. Enter 1 or 2.");
        }
    }

    static void updateContact() {
        String phone = ask("Enter phone of the contact to update: ");
        if (phone == null) return;
        Contact c = phoneIndex.get(phone);
        if (c == null) { System.out.println("Contact not found."); return; }
        System.out.println("Current: " + format(c));

        String name = ask("New name (Enter to keep): ");
        if (name == null) return;
        if (name.isEmpty()) name = c.getName();
        String newPhone = ask("New phone (Enter to keep): ");
        if (newPhone == null) return;
        if (newPhone.isEmpty()) newPhone = c.getPhone();
        String email = ask("New email (Enter to keep): ");
        if (email == null) return;
        if (email.isEmpty()) email = c.getEmail();

        if (!isValidPhone(newPhone)) {
            System.out.println("Invalid phone number. Enter exactly 10 digits.");
            return;
        }
        if (!newPhone.equals(c.getPhone()) && phoneIndex.containsKey(newPhone)) {
            System.out.println("Phone number already exists.");
            return;
        }
        if (!isValidEmail(email)) { System.out.println("Invalid email address."); return; }

        removeFromAll(c);                                        // take out of all three structures
        c.setDetails(name, newPhone, email);                     // change the details
        addToAll(c);                                             // put back, so indexes stay correct
        System.out.println("Contact updated: " + format(c));
    }

    static void deleteContact() {
        String phone = ask("Enter phone of the contact to delete: ");
        if (phone == null) return;
        Contact c = phoneIndex.get(phone);
        if (c == null) { System.out.println("Contact not found."); return; }
        removeFromAll(c);
        System.out.println("Contact deleted: " + format(c));
    }

    /** Directory report: copy the list to an array and sort it by name (insertion sort). */
    static void sortedReport() {
        if (count == 0) { System.out.println("No contacts found."); return; }
        String order = ask("Sort by name  1. Ascending  2. Descending: ");
        if (order == null) return;
        boolean desc = order.equals("2");
        if (!order.equals("1") && !desc) { System.out.println("Invalid choice. Enter 1 or 2."); return; }

        Contact[] a = new Contact[count];
        int n = 0;
        for (Contact c = head; c != null; c = c.getNext()) a[n++] = c;

        for (int i = 1; i < n; i++) {
            Contact key = a[i];
            int j = i - 1;
            while (j >= 0 && (desc ? compare(a[j], key) < 0 : compare(a[j], key) > 0)) {
                a[j + 1] = a[j];
                j--;
            }
            a[j + 1] = key;
        }

        System.out.println("----- Directory report (" + (desc ? "descending" : "ascending") + ") -----");
        for (int i = 0; i < n; i++) System.out.println((i + 1) + ". " + format(a[i]));
    }

    // ---------- main ----------

    static void showMenu() {
        System.out.println();
        System.out.println("===== CONTACT MANAGER =====");
        System.out.println("1. Add contact");
        System.out.println("2. Display contacts");
        System.out.println("3. Search contact");
        System.out.println("4. Update contact");
        System.out.println("5. Delete contact");
        System.out.println("6. Sorted directory report");
        System.out.println("7. Exit");
        System.out.print("Enter your choice: ");
    }

    public static void main(String[] args) {
        loadContacts();                                          // load data at start

        while (true) {
            showMenu();
            if (!sc.hasNextLine()) break;                        // input finished
            String choice = sc.nextLine().trim();

            switch (choice) {
                case "1": addContact();      break;
                case "2": displayContacts(); break;
                case "3": searchContact();   break;
                case "4": updateContact();   break;
                case "5": deleteContact();   break;
                case "6": sortedReport();    break;
                case "7":
                    saveContacts();                              // save data on exit
                    System.out.println("Contacts saved. Goodbye!");
                    return;
                default:
                    System.out.println("Invalid choice. Enter 1 to 7.");
            }
        }
        saveContacts();
    }
}
