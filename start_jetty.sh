#!/bin/bash
# Start Jetty with all dependencies

BASE="$HOME/.m2/repository"
PROJECT="$(dirname "$0")"
cd "$PROJECT"

# Build classpath
CP="target/classes"

# Jetty
for j in jetty-server jetty-servlet jetty-webapp jetty-util jetty-io jetty-http jetty-security jetty-xml; do
    jar=$(ls "$BASE/org/eclipse/jetty/$j/9.4.56.v20240826/"*.jar 2>/dev/null | head -1)
    [ -n "$jar" ] && CP="$CP;$jar"
done

# Servlet API
CP="$CP;$BASE/javax/servlet/javax.servlet-api/4.0.1/javax.servlet-api-4.0.1.jar"

# Database
CP="$CP;$BASE/com/microsoft/sqlserver/mssql-jdbc/12.6.1.jre11/mssql-jdbc-12.6.1.jre11.jar"
CP="$CP;$BASE/com/alibaba/druid/1.2.20/druid-1.2.20.jar"

# JSON
CP="$CP;$BASE/com/google/code/gson/gson/2.10.1/gson-2.10.1.jar"

# POI core
CP="$CP;$BASE/org/apache/poi/poi/5.2.5/poi-5.2.5.jar"
CP="$CP;$BASE/org/apache/poi/poi-ooxml/5.2.5/poi-ooxml-5.2.5.jar"
CP="$CP;$BASE/org/apache/poi/poi-ooxml-lite/5.2.5/poi-ooxml-lite-5.2.5.jar"

# POI transitive
CP="$CP;$BASE/org/apache/commons/commons-compress/1.23.0/commons-compress-1.23.0.jar"
CP="$CP;$BASE/org/apache/commons/commons-math3/3.6.1/commons-math3-3.6.1.jar"
CP="$CP;$BASE/org/apache/commons/commons-collections4/4.4/commons-collections4-4.4.jar"
CP="$CP;$BASE/commons-io/commons-io/2.15.1/commons-io-2.15.1.jar"
CP="$CP;$BASE/com/zaxxer/SparseBitSet/1.3/SparseBitSet-1.3.jar"
CP="$CP;$BASE/org/apache/logging/log4j/log4j-api/2.21.1/log4j-api-2.21.1.jar"
CP="$CP;$BASE/org/apache/xmlbeans/xmlbeans/5.2.0/xmlbeans-5.2.0.jar"

echo "Compiling..."
javac -cp "$CP" -d target/classes src/main/java/com/rollcall/filter/EncodingFilter.java 2>&1
echo "Copying classes..."
mkdir -p src/main/webapp/WEB-INF/classes
cp -r target/classes/* src/main/webapp/WEB-INF/classes/ 2>/dev/null

echo "Starting Jetty on port 8088..."
java -cp ".;$CP" JettyStarter
