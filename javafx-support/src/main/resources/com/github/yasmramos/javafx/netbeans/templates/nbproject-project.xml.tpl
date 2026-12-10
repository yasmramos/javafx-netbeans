<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://www.netbeans.org/ns/project/1">
    <type>org.netbeans.modules.ant.freeform</type>
    <configuration>
        <general-data xmlns="http://www.netbeans.org/ns/freeform-project/2">
            <name>{{title}}</name>
            <properties>
                <property name="src.dir">src</property>
                <property name="resources.dir">resources</property>
            </properties>
            <folders>
                <source-folder>
                    <label>Java Sources</label>
                    <type>java</type>
                    <location>src</location>
                    <encoding>UTF-8</encoding>
                </source-folder>
                <source-folder>
                    <label>Resources</label>
                    <location>resources</location>
                    <encoding>UTF-8</encoding>
                </source-folder>
            </folders>
            <ide-actions>
                <action name="build">
                    <script>build.xml</script>
                    <target>jar</target>
                </action>
                <action name="clean">
                    <script>build.xml</script>
                    <target>clean</target>
                </action>
                <action name="run">
                    <script>build.xml</script>
                    <target>run</target>
                </action>
                <action name="rebuild">
                    <script>build.xml</script>
                    <target>clean</target>
                    <target>jar</target>
                </action>
            </ide-actions>
            <view>
                <items>
                    <source-folder style="packages">
                        <label>Java Sources</label>
                        <location>src</location>
                    </source-folder>
                    <source-folder style="tree">
                        <label>Resources</label>
                        <location>resources</location>
                    </source-folder>
                    <source-file>
                        <label>build.xml</label>
                        <location>build.xml</location>
                    </source-file>
                </items>
                <context-menu>
                    <ide-action name="build"/>
                    <ide-action name="rebuild"/>
                    <ide-action name="clean"/>
                    <ide-action name="run"/>
                </context-menu>
            </view>
            <subprojects/>
        </general-data>
        <java-data xmlns="http://www.netbeans.org/ns/freeform-project-java/4">
            <compilation-unit>
                <package-root>src</package-root>
                <classpath mode="compile">{{javafxClasspath}}</classpath>
                <source-level>{{javaVersion}}</source-level>
            </compilation-unit>
        </java-data>
    </configuration>
</project>
