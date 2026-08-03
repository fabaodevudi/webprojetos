FROM jboss/wildfly:10.1.0.Final

# Copiar o driver do Postgres para o container
COPY postgresql-42.7.3.jar /tmp/postgresql-42.7.3.jar

# Copiar o script CLI de configuracao
COPY configure-wildfly.cli /tmp/configure-wildfly.cli

# Executar a CLI para configurar o servidor de aplicacao
RUN /opt/jboss/wildfly/bin/jboss-cli.sh --file=/tmp/configure-wildfly.cli \
    && rm -rf /opt/jboss/wildfly/standalone/configuration/standalone_xml_history

# Expor portas padrao
EXPOSE 8080 9990

# Inicializar o WildFly escutando em todas as interfaces
CMD ["/opt/jboss/wildfly/bin/standalone.sh", "-b", "0.0.0.0", "-bmanagement", "0.0.0.0"]
