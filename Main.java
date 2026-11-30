import java.util.ArrayList; // Todoを複数入れるリストを作るために使います。
import java.util.List; // Todoを並べて扱うリストの型を使います。

class Todo { // タイトルと済んだかどうかをまとめて持つTodoクラスです。
    String title; // Todoのタイトル（やることの名前）を保存します。
    boolean done; // Todoが済んだかどうかをtrueまたはfalseで保存します。

    Todo(String title, boolean done) { // タイトルと状態を受け取ってTodoを作ります。
        this.title = title; // 受け取ったタイトルをこのTodoに保存します。
        this.done = done; // 受け取った状態をこのTodoに保存します。
    } // Todoを作る処理はここまでです。

    String toItem() { // TodoをHTML風のli（項目を表すタグ）の1行に変えます。
        return "<li>" + (done ? "[済] " : "") + title + "</li>"; // 済みなら[済]を付けた1行を返します。
    } // 1行に変える処理はここまでです。
} // Todoクラスはここまでです。

public class Main { // Javaが実行するクラスの名前をMainにします。
    public static void main(String[] args) { // プログラムはこのmainメソッド（処理の入口）から始まります。
        List<Todo> todos = new ArrayList<>(); // Todoを順番に入れるリスト（一覧）を用意します。
        todos.add(new Todo("牛乳を買う", false)); // まだ済んでいないTodoを1件追加します。
        todos.add(new Todo("ゴミを出す", true)); // 済んだTodoを1件追加します。

        for (Todo todo : todos) { // リストのTodoを先頭から1件ずつ取り出します。
            System.out.println(todo.toItem()); // Todoを1行に変えてターミナル（文字の出力画面）に表示します。
        } // リストを回る繰り返しはここまでです。
    } // mainメソッドはここまでです。
} // Mainクラスはここまでです。