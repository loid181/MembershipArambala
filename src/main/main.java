package main;

import config.config;
import java.sql.SQLException;
import java.util.Scanner;
import java.util.*;

public class main {

    public static void viewTrainers(config db) {
        String trainersQuery = "SELECT T1.u_id, T2.t_id, T1.u_name, T1.u_email, T2.specialty, T2.bio "
                + "FROM tbl_users T1 "
                + "JOIN tbl_trainers T2 ON T1.u_id = T2.u_id "
                + "WHERE T1.u_type = 'Trainer' AND T1.u_status = 'Approved'"; 
        
        String[] trainersHeaders = {"U_ID", "T_ID", "Name", "Email", "Specialty", "Bio"};
        String[] trainersColumns = {"u_id", "t_id", "u_name", "u_email", "specialty", "bio"};
        
        System.out.println("--- Current Approved Trainers ---");
        db.viewRecords(trainersQuery, trainersHeaders, trainersColumns);
        System.out.println("--- End of Trainer List ---");
    }

    public static void updateTrainer(Scanner sc, config db) {
        viewTrainers(db);
        System.out.print("Enter TRAINER USER ID (U_ID) to update: ");
        int uid = 0;
        if (sc.hasNextInt()) {
            uid = sc.nextInt();
        } else {
            System.out.println("Invalid input. Returning to menu.");
            sc.next(); sc.nextLine();
            return;
        }
        sc.nextLine(); 

        System.out.print("Enter new Name (leave blank to skip): ");
        String newName = sc.nextLine();
        if (!newName.isEmpty()) {
            String userUpdateSql = "UPDATE tbl_users SET u_name = ? WHERE u_id = ? AND u_type = 'Trainer'";
            db.updateRecord(userUpdateSql, newName, uid);
        }
        
        System.out.print("Enter new Specialty (leave blank to skip): ");
        String newSpecialty = sc.nextLine();
        System.out.print("Enter new Bio (leave blank to skip): ");
        String newBio = sc.nextLine();
        
        String tIdQry = "SELECT t_id FROM tbl_trainers WHERE u_id = ?";
        java.util.List<java.util.Map<String, Object>> tIdResult = db.fetchRecords(tIdQry, uid);
        
        if (!tIdResult.isEmpty()) {
            int tid = (int) tIdResult.get(0).get("t_id");
            
            String trainerUpdateSql = "UPDATE tbl_trainers SET specialty = COALESCE(NULLIF(?, ''), specialty), bio = COALESCE(NULLIF(?, ''), bio) WHERE t_id = ?";
            db.updateRecord(trainerUpdateSql, newSpecialty, newBio, tid);
            System.out.println("Trainer U_ID " + uid + " updated successfully.");
        } else {
            System.out.println("Error: Trainer profile (T_ID) not found for U_ID " + uid);
        }
    }

    public static void deleteTrainer(Scanner sc, config db) {
        viewTrainers(db);
        System.out.print("Enter TRAINER USER ID (U_ID) to delete (0 to cancel): ");
        int uid = 0;
        if (sc.hasNextInt()) {
            uid = sc.nextInt();
        } else {
            System.out.println("Invalid input. Returning to menu.");
            sc.next(); sc.nextLine();
            return;
        }
        sc.nextLine(); 
        
        if (uid <= 0) return;

        String tIdQry = "SELECT t_id FROM tbl_trainers WHERE u_id = ?";
        java.util.List<java.util.Map<String, Object>> tIdResult = db.fetchRecords(tIdQry, uid);
        
        if (tIdResult.isEmpty()) {
            System.out.println("Error: Trainer profile not found for U_ID " + uid);
            return;
        }
        int tid = (int) tIdResult.get(0).get("t_id");

        String deleteClassesSql = "DELETE FROM tbl_classes WHERE t_id = ?";
        db.deleteRecord(deleteClassesSql, tid);
        System.out.println("Warning: All classes managed by Trainer T_ID " + tid + " have been deleted.");
        
        String deleteTrainerSql = "DELETE FROM tbl_trainers WHERE t_id = ?";
        db.deleteRecord(deleteTrainerSql, tid);

        String deleteUserSql = "DELETE FROM tbl_users WHERE u_id = ?";
        db.deleteRecord(deleteUserSql, uid);

        System.out.println("Trainer U_ID " + uid + " (T_ID " + tid + ") and all associated records deleted successfully.");
    }
    

    public static void viewUsers() {

        String usersQuery = "SELECT u_id, u_name, u_email, u_type, u_status FROM tbl_users WHERE u_status = 'Pending'";
        String[] usersHeaders = {"ID", "Name", "Email", "Type", "Status"};
        String[] usersColumns = {"u_id", "u_name", "u_email", "u_type", "u_status"};
        config db = new config();

        db.viewRecords(usersQuery, usersHeaders, usersColumns);
        System.out.println("--- End of Pending Users List ---");
    }


    public static void viewMembers() {
        String membersQuery = "SELECT * FROM tbl_members";
        String[] membersHeaders = {"m_id", "m_fname", "m_lname", "m_email", "m_phonenumber", "join_date"};
        String[] membersColumns = {"m_id", "m_fname", "m_lname", "m_email", "m_phonenumber", "join_date"};
        config db = new config();
        db.viewRecords(membersQuery, membersHeaders, membersColumns);
    }


    public static void trainerViewClasses(config db, int loggedInUserId) {
        String trainerQry = "SELECT t_id FROM tbl_trainers WHERE u_id = ?";
        java.util.List<java.util.Map<String, Object>> trainerResult = db.fetchRecords(trainerQry, loggedInUserId);
        if (trainerResult.isEmpty()) {
            System.out.println("Error: Trainer profile not found. Cannot view roster.");
            return;
        }
        int trainerId = (int) trainerResult.get(0).get("t_id");

        String classesQuery = "SELECT T1.class_name, T1.schedule, T2.m_fname, T2.m_lname "
                + "FROM tbl_classes T1 "
                + "JOIN tbl_class_enrollment T3 ON T1.class_id = T3.class_id "
                + "JOIN tbl_members T2 ON T3.m_id = T2.m_id "
                + "WHERE T1.t_id = ?";
        
        System.out.println("--- Your Class Roster ---");

        java.util.List<java.util.Map<String, Object>> classRoster = db.fetchRecords(classesQuery, trainerId);

        if (classRoster.isEmpty()) {
            System.out.println("No members enrolled in your classes yet.");
        } else {
            System.out.printf("%-20s | %-15s | %-15s | %-15s\n", "Class", "Schedule", "Member First Name", "Member Last Name");
            System.out.println("------------------------------------------------------------------");
            for (java.util.Map<String, Object> record : classRoster) {
                System.out.printf("%-20s | %-15s | %-15s | %-15s\n",
                    record.get("class_name"),
                    record.get("schedule"),
                    record.get("m_fname"),
                    record.get("m_lname")
                );
            }
        }
        System.out.println("--- End of Roster ---");
    }

    
    public static void memberViewClasses(config db) {
        
        String classesQuery = "SELECT T1.class_id, T1.class_name, T1.schedule, T3.u_name AS trainer_name "
                + "FROM tbl_classes T1 "
                + "JOIN tbl_trainers T2 ON T1.t_id = T2.t_id "
                + "JOIN tbl_users T3 ON T2.u_id = T3.u_id";
        
        String[] classesHeaders = {"ID", "Class Name", "Schedule", "Trainer"};
        String[] classesColumns = {"class_id", "class_name", "schedule", "trainer_name"};

        System.out.println("--- Available Classes ---");
        db.viewRecords(classesQuery, classesHeaders, classesColumns);
        System.out.println("--- End of Classes ---");
    }
    

    public static void enrollInClass(Scanner sc, config db, int memberId) {
        memberViewClasses(db);
        System.out.print("Enter CLASS ID to enroll: ");

        int classId = 0;
        if (sc.hasNextInt()) {
            classId = sc.nextInt();
            sc.nextLine();
        } else {
            System.out.println("Invalid input. Enrollment cancelled.");
            sc.next();
            sc.nextLine();
            return;
        }

        String checkEnrollment = "SELECT COUNT(*) AS enrollment_count FROM tbl_class_enrollment WHERE class_id = ? AND m_id = ?";
        java.util.List<java.util.Map<String, Object>> countResult = db.fetchRecords(checkEnrollment, classId, memberId);
        
        if (!countResult.isEmpty()) {
            long enrollmentCount = ((Number) countResult.get(0).get("enrollment_count")).longValue();
            
            if (enrollmentCount > 0) {
                System.out.println("You are already enrolled in this class.");
                return;
            }
        }
        
        // Fetch the Trainer ID for the class
        String trainerQry = "SELECT t_id FROM tbl_classes WHERE class_id = ?";
        java.util.List<java.util.Map<String, Object>> trainerResult = db.fetchRecords(trainerQry, classId);
        
        if (trainerResult.isEmpty()) {
            System.out.println("Error: Class ID " + classId + " not found. Enrollment cancelled.");
            return;
        }
        int trainerId = (int) trainerResult.get(0).get("t_id");

        String checkCapacityQry = "SELECT max_capacity FROM tbl_classes WHERE class_id = ?";
        String currentEnrollmentQry = "SELECT COUNT(*) AS current_enrollment FROM tbl_class_enrollment WHERE class_id = ?";
        
        java.util.List<java.util.Map<String, Object>> capacityResult = db.fetchRecords(checkCapacityQry, classId);
        java.util.List<java.util.Map<String, Object>> currentEnrollmentResult = db.fetchRecords(currentEnrollmentQry, classId);
        
        // Error check already done above, but keeping for capacity check integrity
        // if (capacityResult.isEmpty()) {
        //     System.out.println("Error: Class ID " + classId + " not found. Enrollment cancelled.");
        //     return;
        // }
        
        int maxCapacity = (int) capacityResult.get(0).get("max_capacity");
        
        long currentEnrollment = 0;
        if (!currentEnrollmentResult.isEmpty()) {
            currentEnrollment = ((Number) currentEnrollmentResult.get(0).get("current_enrollment")).longValue();
        }
        
        if (currentEnrollment >= maxCapacity) {
            System.out.println("Enrollment failed: Class is full (Max Capacity: " + maxCapacity + ").");
            return;
        }
        
        // MODIFIED: Now inserts trainer_id
        String sqlEnroll = "INSERT INTO tbl_class_enrollment(class_id, m_id, trainer_id, enroll_date) VALUES(?, ?, ?, DATE('now'))";
        db.addRecord(sqlEnroll, classId, memberId, trainerId);
        System.out.println("Successfully enrolled! Trainer ID " + trainerId + " recorded.");
    }
    public static void viewMemberProfile(config db, int memberId) {
        String profileQry = "SELECT m_fname, m_lname, m_email, m_phonenumber, join_date FROM tbl_members WHERE m_id = ?";
        java.util.List<java.util.Map<String, Object>> result = db.fetchRecords(profileQry, memberId);

        System.out.println("--- MY PROFILE ---");
        if (result.isEmpty()) {
            System.out.println("Error: Could not retrieve profile data.");
            return;
        }

        java.util.Map<String, Object> member = result.get(0);
        System.out.println("First Name: " + member.get("m_fname"));
        System.out.println("Last Name: " + member.get("m_lname"));
        System.out.println("Email: " + member.get("m_email"));
        System.out.println("Phone: " + member.get("m_phonenumber")); 
        System.out.println("Joined Date: " + member.get("join_date"));
        System.out.println("------------------");
    }


    

    public static void trainerManageClasses(Scanner sc, config db, int loggedInUserId) {

    
        String trainerQry = "SELECT t_id FROM tbl_trainers WHERE u_id = ?";
        java.util.List<java.util.Map<String, Object>> trainerResult = db.fetchRecords(trainerQry, loggedInUserId);
        if (trainerResult.isEmpty()) {
            System.out.println("Error: Trainer profile not found. Cannot manage classes.");
            return;
        }
        int trainerId = (int) trainerResult.get(0).get("t_id");

        boolean managing = true;
        while (managing) {
            System.out.println("\n--- MANAGE MY CLASSES ---");
            System.out.println("1. View My Classes");
            System.out.println("2. Add New Class");
            System.out.println("3. Update Class Details");
            System.out.println("4. Delete Class");
            System.out.println("5. Return to Trainer Dashboard");
            System.out.print("Enter choice: ");

            String choice = sc.next();
            sc.nextLine(); 

            switch (choice) {
                case "1":
                    
                    String viewMyClasses = "SELECT class_id, class_name, schedule, max_capacity FROM tbl_classes WHERE t_id = ?";
                    
                    System.out.println("--- Your Classes ---");
                    java.util.List<java.util.Map<String, Object>> classList = db.fetchRecords(viewMyClasses, trainerId); 

                    if (classList.isEmpty()) {
                        System.out.println("No classes found for this trainer.");
                    } else {
                        System.out.printf("%-5s | %-20s | %-15s | %-8s\n", "ID", "Class Name", "Schedule", "Capacity");
                        System.out.println("-------------------------------------------------------------");
                        for (java.util.Map<String, Object> classRecord : classList) {
                            System.out.printf("%-5d | %-20s | %-15s | %-8d\n", 
                                (int) classRecord.get("class_id"),
                                classRecord.get("class_name"),
                                classRecord.get("schedule"),
                                (int) classRecord.get("max_capacity")
                            );
                        }
                    }
                    System.out.println("--------------------");
                    break;

                case "2":
                    System.out.println("--- ADD NEW CLASS ---");
                    System.out.print("Enter Class Name: ");
                    String name = sc.nextLine();
                    System.out.print("Enter Schedule (e.g., 'Mon 8:00am'): ");
                    String schedule = sc.nextLine();
                    
                    int capacity = 0;
                    System.out.print("Enter Max Capacity: ");
                    if (sc.hasNextInt()) {
                        capacity = sc.nextInt();
                    } else {
                        System.out.println("Invalid input for capacity. Using default capacity of 10.");
                        sc.next();
                        capacity = 10;
                    }
                    sc.nextLine(); 

                    String insertSql = "INSERT INTO tbl_classes(t_id, class_name, schedule, max_capacity) VALUES(?, ?, ?, ?)";
                    db.addRecord(insertSql, trainerId, name, schedule, capacity);
                    System.out.println("Class '" + name + "' added successfully.");
                    break;

                case "3":
                    System.out.println("--- UPDATE CLASS ---");
                    
                    
                    String viewClassesForUpdate = "SELECT class_id, class_name, schedule, max_capacity FROM tbl_classes WHERE t_id = ?";
                    
                    System.out.println("--- Your Classes (to Update) ---");
                    java.util.List<java.util.Map<String, Object>> updateList = db.fetchRecords(viewClassesForUpdate, trainerId); 

                    if (updateList.isEmpty()) {
                        System.out.println("No classes found for this trainer to update.");
                        break;
                    } else {
                        System.out.printf("%-5s | %-20s | %-15s | %-8s\n", "ID", "Class Name", "Schedule", "Capacity");
                        System.out.println("-------------------------------------------------------------");
                        for (java.util.Map<String, Object> classRecord : updateList) {
                            System.out.printf("%-5d | %-20s | %-15s | %-8d\n", 
                                (int) classRecord.get("class_id"),
                                classRecord.get("class_name"),
                                classRecord.get("schedule"),
                                (int) classRecord.get("max_capacity")
                            );
                        }
                        System.out.println("--------------------");
                    }
                    
                    int updateId = 0;
                    System.out.print("Enter CLASS ID to update: ");
                    if (sc.hasNextInt()) {
                        updateId = sc.nextInt();
                    } else {
                        System.out.println("Invalid input for ID. Returning to menu.");
                        sc.next();
                        sc.nextLine();
                        break;
                    }
                    sc.nextLine(); 

                    System.out.print("Enter NEW Class Name: ");
                    String newName = sc.nextLine();
                    System.out.print("Enter NEW Schedule: ");
                    String newSchedule = sc.nextLine();
                    
                    int newCapacity = 0;
                    System.out.print("Enter NEW Max Capacity: ");
                    if (sc.hasNextInt()) {
                        newCapacity = sc.nextInt();
                    } else {
                        System.out.println("Invalid input for capacity. Capacity not updated.");
                        sc.next();
                    }
                    sc.nextLine(); 

                    
                    String updateSql = "UPDATE tbl_classes SET class_name = ?, schedule = ?, max_capacity = ? WHERE class_id = ? AND t_id = ?";
                    db.updateRecord(updateSql, newName, newSchedule, newCapacity, updateId, trainerId);
                    System.out.println("Class ID " + updateId + " updated successfully.");
                    break;

                case "4":
                    System.out.println("--- DELETE CLASS ---");

                    
                    String viewClassesForDelete = "SELECT class_id, class_name FROM tbl_classes WHERE t_id = ?";
                    
                    System.out.println("--- Your Classes (to Delete) ---");
                    java.util.List<java.util.Map<String, Object>> deleteList = db.fetchRecords(viewClassesForDelete, trainerId); 

                    if (deleteList.isEmpty()) {
                        System.out.println("No classes found for this trainer to delete.");
                        break;
                    } else {
                        System.out.printf("%-5s | %-20s \n", "ID", "Class Name");
                        System.out.println("-------------------------");
                        for (java.util.Map<String, Object> classRecord : deleteList) {
                            System.out.printf("%-5d | %-20s \n", 
                                (int) classRecord.get("class_id"),
                                classRecord.get("class_name")
                            );
                        }
                        System.out.println("-------------------------");
                    }
                    

                    int deleteId = 0;
                    System.out.print("Enter CLASS ID to delete: ");
                    if (sc.hasNextInt()) {
                        deleteId = sc.nextInt();
                    } else {
                        System.out.println("Invalid input for ID. Returning to menu.");
                        sc.next();
                        sc.nextLine();
                        break;
                    }
                    sc.nextLine();
                    
                    String deleteEnrollmentSql = "DELETE FROM tbl_class_enrollment WHERE class_id = ?";
                    db.deleteRecord(deleteEnrollmentSql, deleteId);

                    
                    String deleteClassSql = "DELETE FROM tbl_classes WHERE class_id = ? AND t_id = ?";
                    db.deleteRecord(deleteClassSql, deleteId, trainerId);
                    System.out.println("Class ID " + deleteId + " and all enrollments for it have been deleted.");
                    break;

                case "5":
                    managing = false;
                    break;

                default:
                    System.out.println("Invalid choice.");
            }
        }
    }

    
    public static void main(String[] args) throws SQLException {
        Scanner sc = new Scanner(System.in);
        config db = new config();
        db.connectDB();


        boolean isRunning = true;
        boolean isLoggedIn = false;
        String userType = null;
        int loggedInUserId = 0;
        int loggedInMemberId = 0; 

        while (isRunning) {


            if (!isLoggedIn) {
                System.out.println("\nWelcome to the Fitness Membership System!");
                System.out.println("===== MAIN MENU =====");
                System.out.println("1. Login");
                System.out.println("2. Register");
                System.out.println("3. Exit Program");
                System.out.print("Enter choice: ");

                int choice = 0;
                if (sc.hasNextInt()) {
                    choice = sc.nextInt();
                    sc.nextLine();
                } else {
                    System.out.println("Invalid input. Please enter a number.");
                    sc.next();
                    continue;
                }

                switch (choice) {
                    case 1:
                        System.out.print("Enter email: ");
                        String em = sc.next();
                        System.out.print("Enter Password: ");
                        String pas = sc.next();
                        sc.nextLine();

                        String qry = "SELECT * FROM tbl_users WHERE u_email = ? AND u_pass = ?";
                        java.util.List<java.util.Map<String, Object>> result = db.fetchRecords(qry, em, pas);

                        if (result.isEmpty()) {
                            System.out.println("INVALID CREDENTIALS or User not found.");
                        } else {
                            java.util.Map<String, Object> user = result.get(0);
                            String stat = user.get("u_status").toString();
                            String type = user.get("u_type").toString();
                            int uid = (int) user.get("u_id");

                            if (stat.equals("Pending")) {
                                System.out.println("Account is Pending approval. Please contact an Admin.");
                            } else {
                                System.out.println("LOGIN SUCCESS! Welcome " + type + ".");
                                isLoggedIn = true;
                                userType = type;
                                loggedInUserId = uid;

                                
                                if (type.equals("Member")) {
                                    String memberLinkQry = "SELECT m_id FROM tbl_members WHERE m_email = ?";
                                    java.util.List<java.util.Map<String, Object>> memberResult = db.fetchRecords(memberLinkQry, em);
                                    if (!memberResult.isEmpty()) {
                                        loggedInMemberId = (int) memberResult.get(0).get("m_id");
                                    } else {
                                        System.out.println("Error: Linked member record not found. Please contact staff.");
                                        isLoggedIn = false; 
                                    }
                                }
                                
                            }
                        }
                        break;

                    case 2:
                        System.out.print("Enter full user name (First Last): ");
                        String name = sc.nextLine(); 
                        System.out.print("Enter user email: ");
                        String email = sc.next();
                        sc.nextLine();


                        while (true) {
                            String checkQry = "SELECT * FROM tbl_users WHERE u_email = ?";
                            java.util.List<java.util.Map<String, Object>> checkResult = db.fetchRecords(checkQry, email);

                            if (checkResult.isEmpty()) {
                                break;
                            } else {
                                System.out.print("Email already exists. Enter a different email: ");
                                email = sc.next();
                                sc.nextLine();
                            }
                        }


                        System.out.print("Enter user Type (1 - Staff (Admin) / 2 - Trainer / 3 - Member): ");
                        int regTypeChoice = 0;
                        if (sc.hasNextInt()) {
                            regTypeChoice = sc.nextInt();
                            sc.nextLine();
                        } else {
                            System.out.println("Invalid input for type. Defaulting to Member.");
                            sc.next();
                            sc.nextLine();
                            regTypeChoice = 3;
                        }

                        String tp = "";
                        String status = "Approved";

                        if (regTypeChoice == 1) {
                            tp = "Staff";
                            status = "Pending";
                        } else if (regTypeChoice == 2) {
                            tp = "Trainer";
                            
                            status = "Approved"; 
                        } else {
                            tp = "Member";
                            status = "Approved";
                        }

                        System.out.print("Enter Password: ");
                        String pass = sc.next();
                        sc.nextLine();
                        String hashedPassword = config.hashPassword(pass);
                        int memberPhoneNumber = 0;
                        if (tp.equals("Member")) {
                            System.out.print("Enter Phone Number: ");
                            String phoneInput = sc.next();
                            try {
                                memberPhoneNumber = Integer.parseInt(phoneInput);
                            } catch (NumberFormatException e) {
                                System.out.println("Invalid input for phone number. Using 0.");
                            }
                            sc.nextLine();
                        }
                        

                        
                        String insertSql = "INSERT INTO tbl_users(u_name, u_email, u_type, u_status, u_pass) VALUES (?, ?, ?, ?, ?)";
                        db.addRecord(insertSql, name, email, tp, status, hashedPassword);

                        if (status.equals("Pending")) {
                            System.out.println("Registration successful. Account is **Pending** approval.");
                        } else {
                            System.out.println("Registration successful. Account is **Approved**.");

                            
                            String fetchUidQry = "SELECT u_id FROM tbl_users WHERE u_email = ?";
                            java.util.List<java.util.Map<String, Object>> newUidResult = db.fetchRecords(fetchUidQry, email);
                            int newUserId = (newUidResult.isEmpty()) ? -1 : (int) newUidResult.get(0).get("u_id");

                            if (tp.equals("Member")) {
                                String[] nameParts = name.split(" ", 2); 
                                String firstName = nameParts.length > 0 ? nameParts[0] : "";
                                String lastName = nameParts.length > 1 ? nameParts[1] : "";

                                String memberInsertSql = "INSERT INTO tbl_members(m_fname, m_lname, m_email, m_phonenumber, join_date) VALUES(?, ?, ?, ?, DATE('now'))";
                                db.addRecord(memberInsertSql, firstName, lastName, email, memberPhoneNumber); 
                                System.out.println("Member profile created.");
                            } else if (tp.equals("Trainer")) {
                                
                                if (newUserId != -1) {
                                    System.out.print("Enter Trainer Specialty: ");
                                    String specialty = sc.nextLine();
                                    System.out.print("Enter short Bio: ");
                                    String bio = sc.nextLine();

                                    String trainerInsertSql = "INSERT INTO tbl_trainers(u_id, specialty, bio) VALUES(?, ?, ?)";
                                    db.addRecord(trainerInsertSql, newUserId, specialty, bio);
                                    System.out.println("Trainer profile created.");
                                } else {
                                    System.out.println("Error: Failed to link Trainer profile.");
                                }
                            }
                        }
                        break;

                    case 3:
                        System.out.println("Exiting the system. Goodbye!");
                        isRunning = false;
                        break;

                    default:
                        System.out.println("Invalid choice. Please select 1, 2, or 3.");
                }
            }


            else {

                if (userType.equals("Staff")) {
                    System.out.println("\nWELCOME TO STAFF/ADMIN DASHBOARD");
                    System.out.println("1. Approve Pending Accounts");
                    System.out.println("2. Manage Members (CRUD)");
                    System.out.println("3. Manage Trainers (CRUD)");
                    System.out.println("4. Logout");
                    System.out.print("Enter choice: ");

                    int adminChoice = 0;
                    if (sc.hasNextInt()) {
                        adminChoice = sc.nextInt();
                        sc.nextLine();
                    } else {
                        System.out.println("Invalid input. Please enter a number.");
                        sc.next();
                        continue;
                    }

                    switch (adminChoice) {
                        case 1:
                            System.out.println("--- Account Approval ---");
                            viewUsers();
                            System.out.print("Enter ID to Approve (0 to cancel): ");
                            int ids = 0;
                            if (sc.hasNextInt()) {
                                ids = sc.nextInt();
                                sc.nextLine();
                            } else {
                                System.out.println("Invalid input. Returning to menu.");
                                sc.next();
                                sc.nextLine();
                                break;
                            }
                            
                            if (ids > 0) {
                                String sqlUpdate = "UPDATE tbl_users SET u_status = ? WHERE u_id = ?";
                                db.updateRecord(sqlUpdate, "Approved", ids);
                                System.out.println("User ID " + ids + " Approved!");
                            }
                            break;

                        case 2:
                            
                            boolean managingMembers = true;
                            while (managingMembers) {
                                System.out.println("\nSTAFF: MEMBER MANAGEMENT MENU");

                                System.out.println("1. Add Member");
                                System.out.println("2. View Members");
                                System.out.println("3. Update Member");
                                System.out.println("4. Delete Member");
                                System.out.println("5. Return to Staff Dashboard");
                                System.out.print("Enter your choice: ");

                                String staffMemberChoice = sc.next();
                                sc.nextLine();

                                switch (staffMemberChoice) {
                                    case "1":
                                        System.out.println("--- Add Member ---");
                                        System.out.print("Enter first name: ");
                                        String fname = sc.nextLine();
                                        System.out.print("Enter last name: ");
                                        String lname = sc.nextLine();
                                        System.out.print("Enter email: ");
                                        String memEmail = sc.nextLine();
                                        
                                        System.out.print("Enter phone number: ");
                                        String phoneInput = sc.next();
                                        int mphonenumber = 0;
                                        try {
                                            mphonenumber = Integer.parseInt(phoneInput);
                                        } catch (NumberFormatException e) {
                                            System.out.println("Invalid input for phone number. Using 0.");
                                        }
                                        sc.nextLine();

                                        System.out.print("Enter joined date (YYYY-MM-DD): ");
                                        String jdate = sc.next();
                                        sc.nextLine();

                                        String sqlInsert = "INSERT INTO tbl_members(m_fname, m_lname, m_email, m_phonenumber, join_date) VALUES(?, ?, ?, ?, ?)";
                                        db.addRecord(sqlInsert, fname, lname, memEmail, mphonenumber, jdate);
                                        System.out.println("Member added successfully!");
                                        break;
                                    case "2":
                                        viewMembers();
                                        break;
                                    case "3":
                                        System.out.println("--- Update Member ---");
                                        viewMembers();
                                        System.out.print("Enter member ID to update: ");
                                        int mid = 0;
                                        if (sc.hasNextInt()) {
                                            mid = sc.nextInt();
                                            sc.nextLine();
                                        } else {
                                            System.out.println("Invalid input for member ID. Returning to menu.");
                                            sc.next();
                                            sc.nextLine();
                                            break;
                                        }

                                        System.out.print("Enter new first name: ");
                                        String nfname = sc.nextLine();
                                        System.out.print("Enter new last name: ");
                                        String nlname = sc.nextLine();
                                        System.out.print("Enter new email: ");
                                        String nemail = sc.nextLine();

                                        System.out.print("Enter new phone number: ");
                                        phoneInput = sc.next();
                                        int nmphonenumber = 0;
                                        try {
                                            nmphonenumber = Integer.parseInt(phoneInput);
                                        } catch (NumberFormatException e) {
                                            System.out.println("Invalid input for phone number. Not updated.");
                                        }
                                        sc.nextLine();
                                        
                                        System.out.print("Enter new joined date (YYYY-MM-DD): ");
                                        String njdate = sc.next();
                                        sc.nextLine();

                                        String sqlUpdateMember = "UPDATE tbl_members SET m_fname = ?, m_lname = ?, m_email = ?, m_phonenumber = ?, join_date = ? WHERE m_id = ?";
                                        db.updateRecord(sqlUpdateMember, nfname, nlname, nemail, nmphonenumber, njdate, mid);
                                        System.out.println("Member with ID " + mid + " updated successfully!");
                                        break;

                                    case "4":
                                        System.out.println("--- Delete Member ---");

                                        viewMembers();
                                        System.out.print("Enter ID to Delete (0 to cancel): ");
                                        int did = 0;
                                        if (sc.hasNextInt()) {
                                            did = sc.nextInt();
                                            sc.nextLine();
                                        } else {
                                            System.out.println("Invalid input for member ID. Returning to menu.");
                                            sc.next();
                                            sc.nextLine();
                                            break;
                                        }

                                        if (did > 0) {
                                            
                                            String sqlDeleteEnrollments = "DELETE FROM tbl_class_enrollment WHERE m_id = ?";
                                            db.deleteRecord(sqlDeleteEnrollments, did);
                                            
                                            
                                            
                                            String sqlDelete = "DELETE FROM tbl_members WHERE m_id = ?";
                                            db.deleteRecord(sqlDelete, did);
                                            System.out.println("Member ID " + did + " and all their enrollments deleted.");
                                        }
                                        break;

                                    case "5":
                                        managingMembers = false;
                                        System.out.println("Returning to Staff Dashboard.");
                                        break;

                                    default:
                                        System.out.println("Invalid choice in Member Management.");
                                        break;
                                }
                            }
                            break; 

                        case 3:
                            boolean managingTrainers = true;
                            while (managingTrainers) {
                                System.out.println("\nSTAFF: TRAINER MANAGEMENT MENU");
                                System.out.println("1. View Trainers");
                                System.out.println("2. Update Trainer Details");
                                System.out.println("3. Delete Trainer");
                                System.out.println("4. Return to Staff Dashboard");
                                System.out.print("Enter your choice: ");

                                String staffTrainerChoice = sc.next();
                                sc.nextLine();

                                switch (staffTrainerChoice) {
                                    case "1":
                                        viewTrainers(db);
                                        break;
                                    case "2":
                                        updateTrainer(sc, db);
                                        break;
                                    case "3":
                                        deleteTrainer(sc, db);
                                        break;
                                    case "4":
                                        managingTrainers = false;
                                        System.out.println("Returning to Staff Dashboard.");
                                        break;
                                    default:
                                        System.out.println("Invalid choice in Trainer Management.");
                                        break;
                                }
                            }
                            break;

                        case 4:
                            isLoggedIn = false;
                            userType = null;
                            loggedInUserId = 0;
                            loggedInMemberId = 0;
                            System.out.println("Logged out successfully.");
                            break;

                        default:
                            System.out.println("Invalid Staff choice.");
                    }
                } 
                
                else if (userType.equals("Trainer")) {
                    System.out.println("\nWELCOME TO TRAINER DASHBOARD");
                    System.out.println("1. Manage My Classes (Add/Update/Delete)");
                    System.out.println("2. View My Class Roster (Enrolled Clients)");
                    System.out.println("3. Logout");
                    System.out.print("Enter choice: ");

                    String trainerChoice = sc.next();
                    sc.nextLine();

                    switch (trainerChoice) {
                        case "1":
                            trainerManageClasses(sc, db, loggedInUserId);
                            break;
                        case "2":
                            trainerViewClasses(db, loggedInUserId);
                            break;
                        case "3":
                            isLoggedIn = false;
                            userType = null;
                            loggedInUserId = 0;
                            loggedInMemberId = 0;
                            System.out.println("Logged out successfully.");
                            break;
                        default:
                            System.out.println("Invalid Trainer choice.");
                    }
                }

                
                else if (userType.equals("Member")) {
                    System.out.println("\nWELCOME TO MEMBER DASHBOARD");
                    System.out.println("1. View Profile");
                    System.out.println("2. View Available Classes");
                    System.out.println("3. Enroll in a Class");
                    System.out.println("4. Logout");
                    System.out.print("Enter choice: ");

                    String memberChoice = sc.next();
                    sc.nextLine();

                    switch (memberChoice) {
                        case "1":
                            viewMemberProfile(db, loggedInMemberId);
                            break;
                        case "2":
                            memberViewClasses(db);
                            break;
                        case "3":
                            enrollInClass(sc, db, loggedInMemberId);
                            break;
                        case "4":
                            isLoggedIn = false;
                            userType = null;
                            loggedInUserId = 0;
                            loggedInMemberId = 0;
                            System.out.println("Logged out successfully.");
                            break;
                        default:
                            System.out.println("Invalid Member choice.");
                    }
                }
            }
        }
        
        
        try {
            db.closeConnection();
        } catch (Exception e) {
            System.out.println("Error closing database connection: " + e.getMessage());
        }
        sc.close();
    }
}