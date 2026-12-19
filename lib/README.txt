Place the official MySQL Connector/J JDBC driver JAR file in this folder.

Example filename:
  mysql-connector-j-8.4.0.jar
  (or mysql-connector-j-9.x.x.jar)

Official download page:
  https://dev.mysql.com/downloads/connector/j/
  Choose "Platform Independent" and download the ZIP/TAR archive.
  Extract it and copy the mysql-connector-j-*.jar file into this lib/ folder.

Then run ExpenseMate with the lib folder on the classpath:
  Windows:
    java -cp "out;lib/*" Main

  macOS / Linux:
    java -cp "out:lib/*" Main
