import com.sun.net.httpserver.HttpServer; // Java標準の簡易Webサーバーを使います。
import java.net.InetSocketAddress; // 待ち受けるポート番号を指定するために使います。
import java.net.URLDecoder; // URLで変換された文字を元に戻すために使います。

public class App { // このプログラムのクラス名をAppにします。
    public static void main(String[] args) throws Exception { // main（実行開始地点）で例外を呼び出し元に渡せるようにします。
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0); // 8080番ポートでWebサーバーを用意します。
        server.createContext("/", exchange -> { // /（トップページ）への要求を受け取る処理を直接書きます。
            String path = exchange.getRequestURI().getPath(); // アクセスされたパス（URLの末尾部分）を取り出します。
            String message; // 返す文字を入れる変数（値を置いておく箱）を用意します。
            if (path.equals("/hello")) { // pathが/helloと同じか比べます。
                String query = exchange.getRequestURI().getRawQuery(); // URLのクエリ（?の後ろの文字列）を取り出します。
                String name = query == null ? "ゲスト" : URLDecoder.decode(query.substring(5), "UTF-8"); // クエリが無ければゲスト、あればUTF-8で名前を元に戻します。
                message = "こんにちは、" + name + "さん！"; // 名前を挨拶に足して返す文字にします。
            } else if (path.equals("/bye")) { // pathが/byeと同じか比べます。
                message = "さようなら！"; // /byeに返す文字を入れます。
            } else if (path.equals("/menu")) { // pathが/menuと同じか比べます。
                message = "今日の定食はカレー"; // /menuに今日の定食を返します。
            } else { // どちらのパスにも当てはまらないときはこちらを使います。
                message = "ページが見つかりません"; // それ以外のパスに返す文字を入れます。
            } // パスによる振り分けはここまでです。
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