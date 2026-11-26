// Itemクラス（プログラムをまとめる名前）
public class Item { // クラス名はファイル名のItemとそろえます。
    // main（プログラムの実行が始まる場所）
    public static void main(String[] args) { // Javaがここから処理を始めます。
        // String（文字列、文字の並び）型のtitleに買い物の内容を入れます。
        String title = "DMを送る"; // titleは文字列を入れておく名前です。
        // +（文字列をつなぐ記号）で、1行分のHTML文字列を作ります。
        String html = "<li>" + title + "</li>"; // 出来上がりは<li>牛乳を買う</li>です。
        // 作ったHTML文字列をターミナル（コマンドを入力する画面）に1行表示します。
        boolean done = false;
        int count = 3;
        System.out.println(html); // 画面に文字列を出します。
        System.out.println(done);
        System.out.println("いま" + count + "件");
    } // mainの処理はここまでです。
} // Itemクラスはここまでです。