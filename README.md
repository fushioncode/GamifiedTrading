# demo-app

Simple Maven Java demo app created by assistant.

How to build and run

Using Maven (recommended if installed):

```powershell
mvn clean package
mvn test
```

If you don't have Maven you can compile/run with javac/java:

```powershell
cd demo-app
javac -d out src/main/java/com/example/demo/App.java
java -cp out com.example.demo.App
```

Project structure

- `pom.xml` - Maven descriptor
- `src/main/java` - application sources
- `src/test/java` - unit tests (JUnit 5)
