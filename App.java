import com.sun.net.httpserver.HttpServer; // Java標準の簡易Webサーバーを使います。
import java.net.InetSocketAddress; // 待ち受けるポート番号を指定するために使います。

public class App { // このプログラムのクラス名をAppにします。
    public static void main(String[] args) throws Exception { // main（実行開始地点）で例外を呼び出し元に渡せるようにします。
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0); // 8080番ポートでWebサーバーを用意します。
        server.createContext("/", exchange -> { // /（トップページ）への要求を受け取る処理を直接書きます。
            System.out.println("ハンドラが動いた"); // ハンドラが呼び出されたことを表示します。
            String message = "Hello, java!"; // ブラウザに返す文字を用意します。
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8"); // 応答をUTF-8のテキストとして指定します。
            byte[] body = message.getBytes("UTF-8"); // 文字をUTF-8のデータに変換します。
            exchange.sendResponseHeaders(200, body.length); // 成功を示す応答とデータの長さを送ります。
            exchange.getResponseBody().write(body); // 応答データをブラウザへ書き込みます。
            exchange.getResponseBody().close(); // 応答データの送信を終えます。
        }); // /への要求を受け取る設定はここまでです。
        server.start(); // Webサーバーの待ち受けを開始します。
        System.out.println("サーバー起動: http://localhost:8080 （止めるときは Ctrl+C）"); // 起動したことを指定の日本語で表示します。
    } // mainの処理はここまでです。
} // Appクラスはここまでです。