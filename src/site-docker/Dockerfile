
FROM eclipse-temurin:11-jdk-focal

RUN apt-get update
RUN apt-get install -y git wget unzip

WORKDIR /root
RUN wget https://downloads.apache.org/maven/maven-3/3.6.3/binaries/apache-maven-3.6.3-bin.tar.gz
RUN tar -xvf apache-maven-3.6.3-bin.tar.gz
RUN ln -s /root/apache-maven-3.6.3/bin/mvn /usr/bin/mvn

COPY compile.sh /root/compile.sh

WORKDIR /james-project
ENTRYPOINT ["/root/compile.sh"]
