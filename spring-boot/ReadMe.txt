This project makes use of Java 17 Springboot, Maven, MySQL

If you would like to run the tests for yourself, please ensure you have the above mentioned technologies installed and that the following steps have been performed:

	1) Change the root password in the directories "DXC Proj\spring-boot\src\test\resources\application-test.properties" and "DXC Proj\spring-boot\src\main\resources" to your MySQL root password 

	2) Run the sql script "C:\Users\donov\Desktop\DXC Proj\spring-boot\src\main\resources\bookstore_db.sql"

	3) Run the BookstoreApiApplication with an IDE of your choice  

	4) Open a Command Terminal and cd into the "springboot" directory before executing the command "mvn test" to carry out the test cases as defined in "DXC Proj\spring-boot\src\test\java\com\bookstore"