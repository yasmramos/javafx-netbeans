<?xml version="1.0" encoding="UTF-8"?>
<project name="{{artifact}}" default="run" basedir=".">
    <description>{{title}}</description>

    <property name="javafx.version" value="{{javafxVersion}}"/>
    <property name="src.dir" value="${basedir}/src"/>
    <property name="resources.dir" value="${basedir}/resources"/>
    <property name="build.dir" value="${basedir}/build"/>
    <property name="classes.dir" value="${build.dir}/classes"/>
    <property name="dist.dir" value="${basedir}/dist"/>
    <property name="main.class" value="{{plainMainClass}}"/>
    <property name="javafx.modules" value="{{javafxModules}}"/>
    <property name="javafx.args" value=""/>
    <property name="javafx.vmargs" value=""/>
    <property name="javafx.working.dir" value="${basedir}"/>
    <property name="javafx.debug.port" value="5005"/>

    <target name="detect-platform">
        <condition property="javafx.platform" value="win">
            <contains string="${os.name}" substring="Windows"/>
        </condition>
        <condition property="javafx.platform" value="mac-aarch64">
            <and>
                <contains string="${os.name}" substring="Mac"/>
                <or>
                    <equals arg1="${os.arch}" arg2="aarch64"/>
                    <equals arg1="${os.arch}" arg2="arm64"/>
                </or>
            </and>
        </condition>
        <condition property="javafx.platform" value="mac">
            <contains string="${os.name}" substring="Mac"/>
        </condition>
        <condition property="javafx.platform" value="linux-aarch64">
            <and>
                <not><contains string="${os.name}" substring="Windows"/></not>
                <not><contains string="${os.name}" substring="Mac"/></not>
                <or>
                    <equals arg1="${os.arch}" arg2="aarch64"/>
                    <equals arg1="${os.arch}" arg2="arm64"/>
                </or>
            </and>
        </condition>
        <property name="javafx.platform" value="linux"/>
        <property name="javafx.lib" value="${basedir}/lib/javafx/${javafx.platform}"/>
    </target>

    <target name="download-javafx" depends="detect-platform">
        <mkdir dir="${javafx.lib}"/>
        <get src="https://repo1.maven.org/maven2/org/openjfx/javafx-base/${javafx.version}/javafx-base-${javafx.version}-${javafx.platform}.jar"
             dest="${javafx.lib}/javafx-base-${javafx.version}-${javafx.platform}.jar"
             usetimestamp="true"/>
        <get src="https://repo1.maven.org/maven2/org/openjfx/javafx-graphics/${javafx.version}/javafx-graphics-${javafx.version}-${javafx.platform}.jar"
             dest="${javafx.lib}/javafx-graphics-${javafx.version}-${javafx.platform}.jar"
             usetimestamp="true"/>
        <get src="https://repo1.maven.org/maven2/org/openjfx/javafx-controls/${javafx.version}/javafx-controls-${javafx.version}-${javafx.platform}.jar"
             dest="${javafx.lib}/javafx-controls-${javafx.version}-${javafx.platform}.jar"
             usetimestamp="true"/>
{{#fxml}}
        <get src="https://repo1.maven.org/maven2/org/openjfx/javafx-fxml/${javafx.version}/javafx-fxml-${javafx.version}-${javafx.platform}.jar"
             dest="${javafx.lib}/javafx-fxml-${javafx.version}-${javafx.platform}.jar"
             usetimestamp="true"/>
{{/fxml}}
    </target>

    <target name="compile" depends="download-javafx">
        <mkdir dir="${classes.dir}"/>
        <javac srcdir="${src.dir}" destdir="${classes.dir}" release="{{javaVersion}}"
               encoding="UTF-8" includeantruntime="false" debug="true">
            <compilerarg line="--module-path ${javafx.lib} --add-modules ${javafx.modules}"/>
        </javac>
        <copy todir="${classes.dir}" failonerror="false">
            <fileset dir="${resources.dir}" erroronmissingdir="false"/>
        </copy>
    </target>

    <target name="run" depends="compile">
        <java classname="${main.class}" fork="true" failonerror="true"
              dir="${javafx.working.dir}">
            <jvmarg line="--module-path ${javafx.lib} --add-modules ${javafx.modules}"/>
            <jvmarg line="${javafx.vmargs}"/>
            <arg line="${javafx.args}"/>
            <classpath>
                <pathelement location="${classes.dir}"/>
            </classpath>
        </java>
    </target>

    <target name="debug" depends="compile">
        <java classname="${main.class}" fork="true" failonerror="true"
              dir="${javafx.working.dir}">
            <jvmarg line="--module-path ${javafx.lib} --add-modules ${javafx.modules}"/>
            <jvmarg line="${javafx.vmargs}"/>
            <jvmarg line="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:${javafx.debug.port}"/>
            <arg line="${javafx.args}"/>
            <classpath>
                <pathelement location="${classes.dir}"/>
            </classpath>
        </java>
    </target>

    <target name="jar" depends="compile">
        <mkdir dir="${dist.dir}"/>
        <jar destfile="${dist.dir}/{{artifact}}.jar" basedir="${classes.dir}">
            <manifest>
                <attribute name="Main-Class" value="${main.class}"/>
            </manifest>
        </jar>
    </target>

    <target name="clean">
        <delete dir="${build.dir}"/>
        <delete dir="${dist.dir}"/>
    </target>
</project>
