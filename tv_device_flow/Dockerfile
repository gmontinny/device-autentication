# Usar uma versão estável e verificada do Flutter (v3.10.0 com Dart SDK 3.0.0)
FROM fischerscode/flutter:latest

# Definir o diretório de trabalho dentro do container
WORKDIR /app

# Copiar todo o projeto para o diretório de trabalho
COPY . .

# Instalar dependências
RUN flutter pub get

# Habilitar o desenvolvimento web no Flutter
RUN flutter config --enable-web

# Criar diretórios com permissões corretas
RUN mkdir -p /app/build /app/.dart_tool && chmod -R 777 /app/build /app/.dart_tool

# Expor a porta que o servidor web do Flutter irá usar
EXPOSE 8080

# Comando para rodar o aplicativo em modo de desenvolvimento web
# --web-hostname 0.0.0.0 faz com que o servidor seja acessível de fora do container
CMD ["flutter", "run", "-d", "web-server", "--web-hostname", "0.0.0.0", "--web-port", "8080"]
