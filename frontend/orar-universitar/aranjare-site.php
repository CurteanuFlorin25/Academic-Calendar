<?php
/** Butonul care curăță conținutul demonstrativ și scoate imaginea din antet. Totul se poate reface din WordPress. */

if ( ! defined( 'ABSPATH' ) ) {
	exit;
}

function orar_sectiune_aranjare() {
	echo '<hr><h2>Aranjarea site-ului</h2>';
	$rezultat = get_transient( 'orar_aranjare_' . get_current_user_id() );
	if ( is_array( $rezultat ) ) {
		delete_transient( 'orar_aranjare_' . get_current_user_id() );
		echo '<div class="notice notice-success inline"><ul>';
		foreach ( $rezultat as $linie ) {
			echo '<li>' . esc_html( $linie ) . '</li>';
		}
		echo '</ul></div>';
	}
	echo '<p>Scoate imaginea din antet, face din pagina cu <code>[orar]</code> prima pagină, mută la coș „Sample Page” și „Hello world!” și golește bara laterală.<br>';
	echo 'Paginile rămân în coș, iar widgeturile rămân la <em>Inactive Widgets</em>, de unde le poți pune la loc.</p>';
	echo '<form method="post" action="' . esc_url( admin_url( 'admin-post.php' ) ) . '"><input type="hidden" name="action" value="orar_aranjare">';
	wp_nonce_field( 'orar_aranjare' );
	submit_button( 'Aranjează site-ul', 'secondary' );
	echo '</form>';
}

add_action( 'admin_post_orar_aranjare', 'orar_aranjeaza_site' );
function orar_aranjeaza_site() {
	if ( ! current_user_can( 'manage_options' ) ) {
		wp_die( 'Nu ai drepturi pentru această acțiune.', 403 );
	}
	check_admin_referer( 'orar_aranjare' );
	$facut = array( orar_scoate_imaginea(), orar_prima_pagina() );

	foreach ( array( 'sample-page' => 'page', 'hello-world' => 'post' ) as $slug => $tip ) {
		$articol = get_page_by_path( $slug, OBJECT, $tip );
		if ( $articol && 'trash' !== $articol->post_status && wp_trash_post( $articol->ID ) ) {
			$facut[] = '„' . $articol->post_title . '” a fost mutat la coș.';
		}
	}

	$bare = wp_get_sidebars_widgets();
	if ( ! empty( $bare['sidebar-1'] ) ) {
		$bare['wp_inactive_widgets'] = array_merge( $bare['wp_inactive_widgets'] ?? array(), $bare['sidebar-1'] );
		$bare['sidebar-1']           = array();
		wp_set_sidebars_widgets( $bare );
		$facut[] = 'Bara laterală a fost golită.';
	}

	set_transient( 'orar_aranjare_' . get_current_user_id(), $facut, 60 );
	wp_safe_redirect( admin_url( 'options-general.php?page=orar-universitar' ) );
	exit;
}

function orar_scoate_imaginea() {
	set_theme_mod( 'header_image', 'remove-header' );
	remove_theme_mod( 'header_image_data' );
	return 'Imaginea din antet a fost scoasă.';
}

function orar_prima_pagina() {
	foreach ( get_pages( array( 'post_status' => 'publish' ) ) as $pagina ) {
		if ( has_shortcode( $pagina->post_content, 'orar' ) ) {
			update_option( 'show_on_front', 'page' );
			update_option( 'page_on_front', $pagina->ID );
			return 'Prima pagină a site-ului este acum „' . $pagina->post_title . '”.';
		}
	}
	return 'Nu am găsit nicio pagină publicată cu [orar], deci prima pagină a rămas neschimbată.';
}
